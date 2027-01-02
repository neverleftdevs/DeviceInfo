package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppIcons
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val MidnightCardColor = Color(0xFF1A193B)
val MidnightCardShape = RoundedCornerShape(22.dp)
val MidnightPillShape = RoundedCornerShape(999.dp)
val MidnightLavender = Color(0xFF8B93FF)
val MidnightBlue = Color(0xFF60A5FA)
val MidnightPink = Color(0xFFF472B6)
val MidnightGreen = Color(0xFF4ADE80)
val MidnightAmber = Color(0xFFFBBF24)

/**
 * Blue gradient Chipset Hero Card matching the reference screenshots:
 * `#4B56F0 -> #3942B8` gradient, circuit trace lines, white CPU chip icon,
 * `CHIPSET` label + bold SoC name + 3 translucent stat pills (`Mem`, `Stora`, `Cores`).
 */
@Composable
fun ChipsetHeroCard(
    socName: String,
    memGbText: String,
    storageGbText: String,
    coresText: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF4B56F0), Color(0xFF3942B8))
                )
            )
            .testTag("midnight_hero_card")
    ) {
        // Subtle circuit trace background
        Canvas(modifier = Modifier.matchParentSize()) {
            val traceColor = Color.White.copy(alpha = 0.08f)
            val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            drawLine(traceColor, Offset(size.width * 0.72f, 0f), Offset(size.width * 0.72f, size.height * 0.25f), stroke.width)
            drawLine(traceColor, Offset(size.width * 0.72f, size.height * 0.25f), Offset(size.width * 0.92f, size.height * 0.25f), stroke.width)
            drawCircle(traceColor, radius = 3.dp.toPx(), center = Offset(size.width * 0.92f, size.height * 0.25f))
            drawLine(traceColor, Offset(size.width * 0.55f, size.height * 0.55f), Offset(size.width * 0.85f, size.height * 0.55f), stroke.width)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // White CPU chip graphic
                Box(
                    modifier = Modifier.size(60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val pinColor = Color.White.copy(alpha = 0.85f)
                        val pinLen = 6.dp.toPx()
                        val pinW = 2.5.dp.toPx()
                        for (i in 0..3) {
                            val offset = w * (0.28f + i * 0.145f)
                            drawLine(pinColor, Offset(offset, 2.dp.toPx()), Offset(offset, 2.dp.toPx() + pinLen), pinW, StrokeCap.Round)
                            drawLine(pinColor, Offset(offset, h - 2.dp.toPx() - pinLen), Offset(offset, h - 2.dp.toPx()), pinW, StrokeCap.Round)
                            drawLine(pinColor, Offset(2.dp.toPx(), offset), Offset(2.dp.toPx() + pinLen, offset), pinW, StrokeCap.Round)
                            drawLine(pinColor, Offset(w - 2.dp.toPx() - pinLen, offset), Offset(w - 2.dp.toPx(), offset), pinW, StrokeCap.Round)
                        }
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(9.dp.toPx(), 9.dp.toPx()),
                            size = Size(w - 18.dp.toPx(), h - 18.dp.toPx()),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                    }
                    Icon(
                        imageVector = AppIcons.Lucide.Activity,
                        contentDescription = null,
                        tint = Color(0xFF4B56F0),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CHIPSET",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = socName,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroStatPill(value = memGbText, label = "Mem", icon = AppIcons.Lucide.Cpu, modifier = Modifier.weight(1f))
                HeroStatPill(value = storageGbText, label = "Stora", icon = AppIcons.Lucide.HardDrive, modifier = Modifier.weight(1f))
                HeroStatPill(value = coresText, label = "Cores", icon = AppIcons.Lucide.LayoutGrid, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeroStatPill(
    value: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Speedometer arc + ticks + needle matching the Process Vital card.
 */
@Composable
fun SpeedometerGaugeGraphic(
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color = MidnightLavender
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.size(width = 104.dp, height = 74.dp)) {
        val strokeW = 10.dp.toPx()
        val inset = strokeW / 2f + 2.dp.toPx()
        val arcSize = Size(size.width - inset * 2, size.width - inset * 2)
        val topLeft = Offset(inset, 4.dp.toPx())

        drawArc(
            color = accentColor.copy(alpha = 0.22f),
            startAngle = 150f,
            sweepAngle = 240f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        drawArc(
            color = accentColor,
            startAngle = 150f,
            sweepAngle = 240f * clamped,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Needle
        val center = Offset(size.width / 2f, topLeft.y + arcSize.height / 2f)
        val angleDeg = 150f + 240f * clamped
        val rad = angleDeg * (PI / 180.0)
        val needleLen = arcSize.width * 0.34f
        val tip = Offset(
            x = center.x + (cos(rad) * needleLen).toFloat(),
            y = center.y + (sin(rad) * needleLen).toFloat()
        )
        drawLine(Color.White, center, tip, strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(Color.White, radius = 4.dp.toPx(), center = center)
        drawCircle(accentColor, radius = 2.dp.toPx(), center = center)
    }
}

/**
 * 4-module RAM stick illustration with gold pins matching the Memory Vital card.
 */
@Composable
fun RamStickGraphic(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = MidnightPink
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.size(width = 104.dp, height = 64.dp)) {
        val boardH = 38.dp.toPx()
        val boardY = 8.dp.toPx()
        drawRoundRect(
            color = Color(0xFF2B2A5A),
            topLeft = Offset(0f, boardY),
            size = Size(size.width, boardH),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
        )
        val slots = 4
        val gap = 5.dp.toPx()
        val slotW = (size.width - gap * (slots + 1)) / slots
        val slotH = boardH - 10.dp.toPx()
        for (i in 0 until slots) {
            val x = gap + i * (slotW + gap)
            val threshold = (i + 1) / slots.toFloat()
            val slotFill = if (clamped >= threshold) 1f else ((clamped - i / slots.toFloat()) * slots).coerceIn(0f, 1f)
            drawRoundRect(
                color = Color(0xFF3E3D72),
                topLeft = Offset(x, boardY + 5.dp.toPx()),
                size = Size(slotW, slotH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            if (slotFill > 0f) {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(x, boardY + 5.dp.toPx()),
                    size = Size(slotW * slotFill, slotH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        // Gold pins
        val pinY = boardY + boardH + 3.dp.toPx()
        val pinCount = 10
        val pinGap = 4.dp.toPx()
        val pinW = (size.width - pinGap * (pinCount + 1)) / pinCount
        for (i in 0 until pinCount) {
            val px = pinGap + i * (pinW + pinGap)
            drawRoundRect(
                color = MidnightAmber,
                topLeft = Offset(px, pinY),
                size = Size(pinW, 6.dp.toPx()),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
        }
    }
}

/**
 * 3D stacked disk cylinder illustration matching the Storage Vital card.
 */
@Composable
fun StorageCylinderGraphic(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = MidnightBlue
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.size(width = 76.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height
        val ovalH = 14.dp.toPx()
        // Base cylinder body
        drawRoundRect(
            color = Color(0xFF2D2C5E),
            topLeft = Offset(4.dp.toPx(), ovalH / 2f),
            size = Size(w - 8.dp.toPx(), h - ovalH),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        // Filled bottom portion
        val fillH = ((h - ovalH) * clamped).coerceAtLeast(ovalH)
        drawRoundRect(
            color = fillColor.copy(alpha = 0.85f),
            topLeft = Offset(4.dp.toPx(), h - ovalH / 2f - fillH),
            size = Size(w - 8.dp.toPx(), fillH),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        // Top cap
        drawOval(
            color = Color(0xFF3E3D7A),
            topLeft = Offset(4.dp.toPx(), 0f),
            size = Size(w - 8.dp.toPx(), ovalH)
        )
        // Middle divider ring
        drawOval(
            color = Color(0xFF1A193B).copy(alpha = 0.35f),
            topLeft = Offset(4.dp.toPx(), h * 0.44f),
            size = Size(w - 8.dp.toPx(), ovalH * 0.8f),
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}

/**
 * Horizontal battery graphic matching the Battery Vital card.
 */
@Composable
fun BatteryHorizontalGraphic(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = MidnightAmber
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.size(width = 96.dp, height = 54.dp)) {
        val bodyW = size.width - 8.dp.toPx()
        val bodyH = size.height - 6.dp.toPx()
        drawRoundRect(
            color = Color(0xFF2B2A5A),
            topLeft = Offset(0f, 3.dp.toPx()),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        // Battery tip
        drawRoundRect(
            color = Color(0xFF3E3D72),
            topLeft = Offset(bodyW + 2.dp.toPx(), size.height * 0.32f),
            size = Size(6.dp.toPx(), size.height * 0.36f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        if (clamped > 0f) {
            val pad = 4.dp.toPx()
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(pad, 3.dp.toPx() + pad),
                size = Size(((bodyW - pad * 2) * clamped).coerceAtLeast(6.dp.toPx()), bodyH - pad * 2),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
            )
        }
    }
}

/**
 * Smooth sparkline chart with optional gradient fill and end dot.
 */
@Composable
fun MidnightSparkline(
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 72.dp,
    minY: Float = 0f,
    maxY: Float? = null,
    showEndDot: Boolean = true
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        if (values.isEmpty()) return@Canvas
        val pts = if (values.size == 1) listOf(values[0], values[0]) else values
        val effectiveMax = (maxY ?: (pts.maxOrNull() ?: 1f)).coerceAtLeast(minY + 0.001f)
        val range = effectiveMax - minY
        val padY = 6.dp.toPx()
        val usableH = (size.height - padY * 2).coerceAtLeast(1f)
        val stepX = size.width / (pts.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()

        pts.forEachIndexed { idx, v ->
            val norm = ((v - minY) / range).coerceIn(0f, 1f)
            val x = idx * stepX
            val y = padY + usableH * (1f - norm)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                val prevNorm = ((pts[idx - 1] - minY) / range).coerceIn(0f, 1f)
                val prevX = (idx - 1) * stepX
                val prevY = padY + usableH * (1f - prevNorm)
                val ctrlX = (prevX + x) / 2f
                linePath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                fillPath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
            }
            if (idx == pts.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.30f), Color.Transparent),
                startY = 0f,
                endY = size.height
            )
        )
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        if (showEndDot) {
            val lastNorm = ((pts.last() - minY) / range).coerceIn(0f, 1f)
            val lastX = (pts.size - 1) * stepX
            val lastY = padY + usableH * (1f - lastNorm)
            drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(lastX, lastY))
        }
    }
}

enum class MidnightTab(val label: String) {
    LIVE("Live"),
    HARDWARE("Hardware"),
    SYSTEM("System")
}

/**
 * Exact floating pill bottom navigation bar + separate floating action button on the right,
 * matching the reference screenshots.
 */
@Composable
fun MidnightFloatingBottomBar(
    selectedTab: MidnightTab,
    onSelectTab: (MidnightTab) -> Unit,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("midnight_bottom_bar"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(58.dp),
            shape = MidnightPillShape,
            color = Color(0xFF1F1E46),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MidnightTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    val icon = when (tab) {
                        MidnightTab.LIVE -> AppIcons.Lucide.Activity
                        MidnightTab.HARDWARE -> AppIcons.Lucide.Cpu
                        MidnightTab.SYSTEM -> AppIcons.Outlined.Android
                    }
                    Surface(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(MidnightPillShape)
                            .clickable { onSelectTab(tab) }
                            .testTag("midnight_tab_${tab.name.lowercase()}"),
                        shape = MidnightPillShape,
                        color = if (selected) MidnightLavender else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (selected) 16.dp else 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = if (selected) Color(0xFF0D0B21) else Color(0xFFC8C9E6),
                                modifier = Modifier.size(19.dp)
                            )
                            if (selected) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color(0xFF0D0B21),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Separate floating square action button on the right
        Surface(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onActionClick)
                .testTag("midnight_tools_button"),
            shape = RoundedCornerShape(18.dp),
            color = MidnightLavender,
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.Lucide.FileText,
                    contentDescription = "Tools & Actions",
                    tint = Color(0xFF0D0B21),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
