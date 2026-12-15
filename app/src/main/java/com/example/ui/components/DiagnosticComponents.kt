package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.Cancel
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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.SpecRow
import com.example.model.StatusTone
import com.example.ui.theme.AnimatedExpandChevron
import com.example.ui.theme.AnimatedNumericLabel
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoValueStyle
import com.example.ui.theme.pressableScale
import com.example.ui.theme.rememberReducedMotionEnabled

@Composable
fun amoledCardBorder(alpha: Float = 0.7f): BorderStroke? =
    if (LocalIsAmoledTheme.current) {
        BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = alpha))
    } else {
        null
    }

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
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

fun semanticIconForTone(tone: StatusTone): ImageVector = when (tone) {
    StatusTone.POSITIVE -> Icons.Rounded.CheckCircle
    StatusTone.WARNING -> Icons.Rounded.Warning
    StatusTone.CRITICAL -> Icons.Rounded.Cancel
    StatusTone.INFO -> Icons.Rounded.Info
    StatusTone.NEUTRAL -> Icons.AutoMirrored.Rounded.HelpOutline
}

@Composable
fun StatusPill(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
    icon: ImageVector? = semanticIconForTone(tone)
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val (targetAccent, targetContainer, targetOnContainer) = StatusColorsFor(tone)
    val colorSpec = if (reducedMotion) {
        tween<Color>(durationMillis = 0)
    } else {
        tween<Color>(durationMillis = DeviceInfoMotion.DURATION_STANDARD_MS, easing = DeviceInfoMotion.StandardEasing)
    }
    val accent by animateColorAsState(targetAccent, colorSpec, label = "pill_accent")
    val container by animateColorAsState(targetContainer, colorSpec, label = "pill_container")
    val onContainer by animateColorAsState(targetOnContainer, colorSpec, label = "pill_on_container")

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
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
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            AnimatedContent(
                targetState = text,
                transitionSpec = { DeviceInfoMotion.stateCrossFade(reducedMotion) },
                label = "pill_text"
            ) { labelText ->
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelMedium,
                    color = onContainer,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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

@Composable
fun SpecRowItem(
    row: SpecRow,
    onCopy: ((String, String) -> Unit)? = null,
    showDivider: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val valueColor = if (row.tone != null) {
        val reducedMotion = rememberReducedMotionEnabled()
        val targetValueColor = StatusColorsFor(row.tone).first
        val animated by animateColorAsState(
            targetValue = targetValueColor,
            animationSpec = if (reducedMotion) tween(0) else tween(DeviceInfoMotion.DURATION_STANDARD_MS),
            label = "spec_row_color"
        )
        animated
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val clickableModifier = if (onCopy != null) {
        Modifier
            .fillMaxWidth()
            .pressableScale(interactionSource = interactionSource, pressedScale = 0.992f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = { onCopy(row.label, row.value) }
            )
            .minimumInteractiveComponentSize()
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
                    style = MaterialTheme.typography.bodySmall,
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
            if (onCopy != null) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy ${row.label}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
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
    testTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    val headerInteractionSource = remember { MutableInteractionSource() }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .pressableScale(interactionSource = headerInteractionSource, pressedScale = 0.99f)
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
                    .clickable(
                        interactionSource = headerInteractionSource,
                        indication = ripple(),
                        onClick = { expanded = !expanded }
                    )
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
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
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (badgeText != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(text = badgeText, tone = badgeTone)
                }
                Spacer(modifier = Modifier.width(8.dp))
                AnimatedExpandChevron(
                    expanded = expanded,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = DeviceInfoMotion.expandEnter(reducedMotion),
                exit = DeviceInfoMotion.expandExit(reducedMotion)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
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
    centerSubLabel: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    size: Dp = 88.dp,
    strokeWidth: Dp = 9.dp,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val animatedProgressState = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else DeviceInfoMotion.meterSpring(),
        label = "metric_gauge"
    )
    val animatedAccentState = animateColorAsState(
        targetValue = accentColor,
        animationSpec = if (reducedMotion) tween(0) else tween(DeviceInfoMotion.DURATION_STANDARD_MS),
        label = "metric_gauge_accent"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = animatedAccentState.value,
                startAngle = 135f,
                sweepAngle = 270f * animatedProgressState.value,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedNumericLabel(
                text = centerLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = centerSubLabel,
                style = MonoCaptionStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
    val animatedAccentState = animateColorAsState(
        targetValue = accentColor,
        animationSpec = if (reducedMotion) tween(0) else tween(DeviceInfoMotion.DURATION_STANDARD_MS),
        label = "linear_meter_accent"
    )
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                val corner = CornerRadius(this.size.height / 2f, this.size.height / 2f)
                drawRoundRect(
                    color = trackColor,
                    cornerRadius = corner
                )
                val fillWidth = (this.size.width * animatedProgressState.value).coerceIn(0f, this.size.width)
                if (fillWidth > 0f) {
                    drawRoundRect(
                        color = animatedAccentState.value,
                        size = Size(fillWidth, this.size.height),
                        cornerRadius = corner
                    )
                }
            }
    )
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
        shape = MaterialTheme.shapes.medium,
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
                color = onContainer
            )
        }
    }
}
