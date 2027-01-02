package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import com.example.model.CpuCoreFrequency
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalMidnightPalette
import com.example.ui.theme.rememberReducedMotionEnabled
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

val MidnightCardShape = RoundedCornerShape(22.dp)
val MidnightPillShape = RoundedCornerShape(999.dp)

@Composable
fun MidnightCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalMidnightPalette.current.card,
    shape: RoundedCornerShape = MidnightCardShape,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalMidnightPalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(0.75.dp, palette.cardBorder),
        shadowElevation = if (palette.isDark) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            content = content
        )
    }
}

/**
 * Iconic scalloped cookie/clover badge matching the section headers in all 6 reference screenshots.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MidnightScallopBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    polygon: RoundedPolygon = BonnetMaterialShapes.Cookie7,
    size: Dp = 34.dp,
    iconSize: Dp = 17.dp,
    bgAlpha: Float = 0.18f
) {
    val shape = remember(polygon) { polygon.toShape() }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(tint.copy(alpha = bgAlpha)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun MidnightIconTile(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    iconSize: Dp = 16.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.16f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MidnightSectionHeader(
    title: String,
    icon: ImageVector,
    iconTint: Color = LocalMidnightPalette.current.lavender,
    polygon: RoundedPolygon = BonnetMaterialShapes.Cookie7,
    trailingCount: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onActionClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onActionClick)
                        .padding(vertical = 4.dp)
                } else {
                    Modifier.padding(vertical = 4.dp)
                }
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MidnightScallopBadge(icon = icon, tint = iconTint, polygon = polygon)
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.ink
            )
        }
        when {
            onActionClick != null -> {
                Surface(
                    shape = CircleShape,
                    color = palette.cardElevated,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.Lucide.ChevronRight,
                            contentDescription = "Open $title",
                            tint = palette.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            trailingCount != null -> {
                Text(
                    text = trailingCount,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.inkMuted
                )
            }
        }
    }
}

/**
 * Rich electric royal-indigo Chipset Hero Card with glowing radial highlight,
 * PCB trace lines + via nodes, white CPU die icon with contextual inner glyph,
 * uppercase CHIPSET eyebrow, bold SoC name, and 3 frosted stat pills.
 */
@Composable
fun ChipsetHeroCard(
    socName: String,
    memGbText: String,
    storageGbText: String,
    coresText: String,
    chipIcon: ImageVector = AppIcons.Lucide.Activity,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.heroStart, palette.heroMid, palette.heroEnd)
                )
            )
            .testTag("midnight_hero_card")
    ) {
        // Radial glow + PCB circuit board traces with circular via nodes
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.18f),
                    radius = size.width * 0.55f
                ),
                center = Offset(size.width * 0.14f, size.height * 0.18f),
                radius = size.width * 0.55f
            )

            val traceColor = Color.White.copy(alpha = 0.12f)
            val strokeW = 1.5.dp.toPx()

            // Upper-right stepped trace
            val p1 = Path().apply {
                moveTo(size.width * 0.62f, 0f)
                lineTo(size.width * 0.72f, size.height * 0.20f)
                lineTo(size.width * 0.90f, size.height * 0.20f)
            }
            drawPath(p1, traceColor, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(traceColor, 3.2.dp.toPx(), Offset(size.width * 0.90f, size.height * 0.20f))

            // Right horizontal trace
            val p2 = Path().apply {
                moveTo(size.width * 0.50f, size.height * 0.42f)
                lineTo(size.width * 0.80f, size.height * 0.42f)
                lineTo(size.width * 0.87f, size.height * 0.56f)
                lineTo(size.width, size.height * 0.56f)
            }
            drawPath(p2, traceColor, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(traceColor, 2.8.dp.toPx(), Offset(size.width * 0.80f, size.height * 0.42f))

            // Bottom subtle diagonal trace
            val p3 = Path().apply {
                moveTo(size.width * 0.18f, size.height * 0.56f)
                lineTo(size.width * 0.28f, size.height * 0.68f)
                lineTo(size.width * 0.44f, size.height * 0.68f)
            }
            drawPath(p3, traceColor, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(traceColor, 2.5.dp.toPx(), Offset(size.width * 0.44f, size.height * 0.68f))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Glowing white CPU chip package
                Box(
                    modifier = Modifier.size(64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val pinColor = Color.White.copy(alpha = 0.82f)
                        val pinLen = 7.dp.toPx()
                        val pinW = 2.6.dp.toPx()
                        for (i in 0..3) {
                            val t = w * (0.27f + i * 0.153f)
                            drawLine(pinColor, Offset(t, 2.dp.toPx()), Offset(t, 2.dp.toPx() + pinLen), pinW, StrokeCap.Round)
                            drawLine(pinColor, Offset(t, h - 2.dp.toPx() - pinLen), Offset(t, h - 2.dp.toPx()), pinW, StrokeCap.Round)
                            drawLine(pinColor, Offset(2.dp.toPx(), t), Offset(2.dp.toPx() + pinLen, t), pinW, StrokeCap.Round)
                            drawLine(pinColor, Offset(w - 2.dp.toPx() - pinLen, t), Offset(w - 2.dp.toPx(), t), pinW, StrokeCap.Round)
                        }
                        // Outer soft glow
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.20f),
                            topLeft = Offset(7.dp.toPx(), 7.dp.toPx()),
                            size = Size(w - 14.dp.toPx(), h - 14.dp.toPx()),
                            cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx())
                        )
                        // White chip body
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(10.dp.toPx(), 10.dp.toPx()),
                            size = Size(w - 20.dp.toPx(), h - 20.dp.toPx()),
                            cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx())
                        )
                    }
                    Icon(
                        imageVector = chipIcon,
                        contentDescription = null,
                        tint = palette.heroMid,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CHIPSET",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White.copy(alpha = 0.80f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = socName,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 21.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.ExtraBold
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
                HeroStatPill(value = memGbText, label = "Mem", icon = AppIcons.Lucide.MemoryStick, modifier = Modifier.weight(1f))
                HeroStatPill(value = storageGbText, label = "Storage", icon = AppIcons.Lucide.HardDrive, modifier = Modifier.weight(1f))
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
        shape = RoundedCornerShape(15.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.5.sp,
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
                    tint = Color.White.copy(alpha = 0.80f),
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Animated speedometer arc with radial tick marks, gradient iris arc, needle & pivot cap.
 */
@Composable
fun SpeedometerGaugeGraphic(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    val reducedMotion = rememberReducedMotionEnabled()
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "speedometer_progress"
    )

    Canvas(modifier = modifier.size(width = 108.dp, height = 74.dp)) {
        val strokeW = 10.dp.toPx()
        val inset = strokeW / 2f + 3.dp.toPx()
        val diameter = size.width - inset * 2
        val arcSize = Size(diameter, diameter)
        val topLeft = Offset(inset, 4.dp.toPx())
        val center = Offset(size.width / 2f, topLeft.y + diameter / 2f)

        // Track
        drawArc(
            color = palette.lavender.copy(alpha = 0.20f),
            startAngle = 150f,
            sweepAngle = 240f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Subtle inner radial tick marks
        val tickRadiusOuter = diameter / 2f - strokeW * 0.85f
        val tickRadiusInner = tickRadiusOuter - 4.5.dp.toPx()
        for (i in 0..8) {
            val deg = 150f + i * (240f / 8f)
            val rad = deg * (PI / 180.0)
            drawLine(
                color = palette.inkMuted.copy(alpha = if (i % 2 == 0) 0.55f else 0.28f),
                start = Offset(center.x + (cos(rad) * tickRadiusInner).toFloat(), center.y + (sin(rad) * tickRadiusInner).toFloat()),
                end = Offset(center.x + (cos(rad) * tickRadiusOuter).toFloat(), center.y + (sin(rad) * tickRadiusOuter).toFloat()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Progress arc
        if (animated > 0.005f) {
            drawArc(
                brush = Brush.horizontalGradient(
                    colors = listOf(palette.heroStart, palette.lavender)
                ),
                startAngle = 150f,
                sweepAngle = 240f * animated,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }

        // Needle + dual-ring pivot cap
        val angleDeg = 150f + 240f * animated
        val rad = angleDeg * (PI / 180.0)
        val needleLen = diameter * 0.34f
        val tip = Offset(
            x = center.x + (cos(rad) * needleLen).toFloat(),
            y = center.y + (sin(rad) * needleLen).toFloat()
        )
        drawLine(palette.ink, center, tip, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(palette.ink, radius = 5.5.dp.toPx(), center = center)
        drawCircle(palette.lavender, radius = 2.6.dp.toPx(), center = center)
    }
}

/**
 * Detailed 4-chip DIMM RAM module with beveled slots, inner sheen, and 10 gold contact pins.
 */
@Composable
fun RamStickGraphic(
    progress: Float,
    modifier: Modifier = Modifier,
    width: Dp = 112.dp,
    height: Dp = 64.dp
) {
    val palette = LocalMidnightPalette.current
    val reducedMotion = rememberReducedMotionEnabled()
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "ram_fill"
    )

    Canvas(modifier = modifier.size(width = width, height = height)) {
        val boardH = size.height * 0.60f
        val boardY = size.height * 0.12f
        val corner = CornerRadius(7.dp.toPx(), 7.dp.toPx())

        // Outer PCB chassis
        drawRoundRect(
            color = palette.chassis,
            topLeft = Offset(0f, boardY),
            size = Size(size.width, boardH),
            cornerRadius = corner
        )
        // Top highlight rim
        drawRoundRect(
            color = Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.45f),
            topLeft = Offset(1.dp.toPx(), boardY + 1.dp.toPx()),
            size = Size(size.width - 2.dp.toPx(), 2.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )

        val slots = 4
        val gap = 5.dp.toPx()
        val slotW = (size.width - gap * (slots + 1)) / slots
        val slotH = boardH - 10.dp.toPx()
        for (i in 0 until slots) {
            val x = gap + i * (slotW + gap)
            val y = boardY + 5.dp.toPx()
            val slotFill = ((animated * slots) - i).coerceIn(0f, 1f)
            drawRoundRect(
                color = palette.chassisLight.copy(alpha = 0.65f),
                topLeft = Offset(x, y),
                size = Size(slotW, slotH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            if (slotFill > 0f) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.pink.copy(alpha = 0.95f), palette.pink.copy(alpha = 0.72f))
                    ),
                    topLeft = Offset(x, y),
                    size = Size(slotW * slotFill, slotH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }

        // 10 gold contact pins
        val pinY = boardY + boardH + 4.dp.toPx()
        val pinCount = 10
        val pinGap = 3.5.dp.toPx()
        val pinW = (size.width - pinGap * (pinCount + 1)) / pinCount
        for (i in 0 until pinCount) {
            val px = pinGap + i * (pinW + pinGap)
            drawRoundRect(
                color = palette.amber,
                topLeft = Offset(px, pinY),
                size = Size(pinW, 6.5.dp.toPx()),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
        }
    }
}

/**
 * True isometric 3D dual-platter hard drive cylinder matching the Storage card.
 */
@Composable
fun StorageCylinderGraphic(
    progress: Float,
    modifier: Modifier = Modifier,
    width: Dp = 78.dp,
    height: Dp = 74.dp
) {
    val palette = LocalMidnightPalette.current
    val reducedMotion = rememberReducedMotionEnabled()
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "storage_fill"
    )

    Canvas(modifier = modifier.size(width = width, height = height)) {
        val w = size.width
        val h = size.height
        val ovalH = 14.dp.toPx()
        val sidePad = 4.dp.toPx()
        val cylW = w - sidePad * 2

        // Bottom ambient shadow
        drawOval(
            color = palette.blue.copy(alpha = 0.18f),
            topLeft = Offset(sidePad - 2.dp.toPx(), h - ovalH * 0.9f),
            size = Size(cylW + 4.dp.toPx(), ovalH * 0.95f)
        )

        // Full cylinder body
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(palette.chassis, palette.chassisLight, palette.chassis)
            ),
            topLeft = Offset(sidePad, ovalH / 2f),
            size = Size(cylW, h - ovalH - 2.dp.toPx()),
            cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx())
        )

        // Filled glowing blue portion
        val usableBodyH = h - ovalH - 2.dp.toPx()
        val fillH = (usableBodyH * animated).coerceAtLeast(ovalH * 0.8f)
        val fillTop = (ovalH / 2f) + (usableBodyH - fillH)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(palette.blue.copy(alpha = 0.72f), palette.blue, palette.blue.copy(alpha = 0.78f))
            ),
            topLeft = Offset(sidePad, fillTop),
            size = Size(cylW, fillH),
            cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx())
        )
        // Bright liquid/data meniscus ellipse at fill top
        drawOval(
            color = Color.White.copy(alpha = 0.28f),
            topLeft = Offset(sidePad, fillTop - ovalH * 0.35f),
            size = Size(cylW, ovalH * 0.75f)
        )

        // Upper middle platter ring
        drawOval(
            color = palette.card.copy(alpha = 0.35f),
            topLeft = Offset(sidePad, h * 0.40f),
            size = Size(cylW, ovalH * 0.75f),
            style = Stroke(width = 1.6.dp.toPx())
        )

        // Top glossy cap
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(palette.chassisLight, palette.chassis)
            ),
            topLeft = Offset(sidePad, 0f),
            size = Size(cylW, ovalH)
        )
        drawOval(
            color = Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.55f),
            topLeft = Offset(sidePad + 1.dp.toPx(), 1.dp.toPx()),
            size = Size(cylW - 2.dp.toPx(), ovalH - 2.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

/**
 * Horizontal metallic battery graphic with dynamic color fill, glass sheen, and charging bolt.
 */
@Composable
fun BatteryHorizontalGraphic(
    progress: Float,
    isCharging: Boolean = false,
    modifier: Modifier = Modifier,
    width: Dp = 102.dp,
    height: Dp = 54.dp
) {
    val palette = LocalMidnightPalette.current
    val reducedMotion = rememberReducedMotionEnabled()
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "battery_fill"
    )
    val fillColor by animateColorAsState(
        targetValue = when {
            isCharging -> palette.green
            progress <= 0.18f -> palette.pink
            progress <= 0.38f -> palette.amber
            else -> palette.green
        },
        label = "battery_color"
    )

    Box(
        modifier = modifier.size(width = width, height = height),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bodyW = size.width - 9.dp.toPx()
            val bodyH = size.height - 6.dp.toPx()
            drawRoundRect(
                color = palette.chassis,
                topLeft = Offset(0f, 3.dp.toPx()),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx())
            )
            // Rim border
            drawRoundRect(
                color = palette.chassisLight,
                topLeft = Offset(0f, 3.dp.toPx()),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
            // Right terminal nub
            drawRoundRect(
                color = palette.chassisLight,
                topLeft = Offset(bodyW + 2.dp.toPx(), size.height * 0.31f),
                size = Size(6.dp.toPx(), size.height * 0.38f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            if (animated > 0f) {
                val pad = 5.dp.toPx()
                val fillW = ((bodyW - pad * 2) * animated).coerceAtLeast(8.dp.toPx())
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(fillColor, fillColor.copy(alpha = 0.78f))
                    ),
                    topLeft = Offset(pad, 3.dp.toPx() + pad),
                    size = Size(fillW, bodyH - pad * 2),
                    cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                )
                // Glass highlight streak
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(pad + 3.dp.toPx(), 3.dp.toPx() + pad + 2.dp.toPx()),
                    size = Size((fillW - 6.dp.toPx()).coerceAtLeast(0f), 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
        if (isCharging) {
            Icon(
                imageVector = AppIcons.Outlined.Bolt,
                contentDescription = "Charging",
                tint = Color.White,
                modifier = Modifier
                    .padding(end = 9.dp)
                    .size(22.dp)
            )
        }
    }
}

/**
 * Vertical glowing smartphone display mockup (matches Hardware Display card in Screenshot 6).
 */
@Composable
fun PhoneDisplayMockupGraphic(modifier: Modifier = Modifier) {
    val palette = LocalMidnightPalette.current
    Canvas(modifier = modifier.size(width = 66.dp, height = 114.dp)) {
        // Outer body bezel
        drawRoundRect(
            color = palette.chassisLight,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )
        // Glowing screen panel
        val pad = 3.5.dp.toPx()
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(palette.heroStart, palette.heroMid, palette.blue)
            ),
            topLeft = Offset(pad, pad),
            size = Size(size.width - pad * 2, size.height - pad * 2),
            cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx())
        )
        // Diagonal glass sheen
        val sheen = Path().apply {
            moveTo(pad, size.height * 0.60f)
            lineTo(size.width - pad, size.height * 0.18f)
            lineTo(size.width - pad, size.height * 0.36f)
            lineTo(pad, size.height * 0.78f)
            close()
        }
        drawPath(sheen, Color.White.copy(alpha = 0.14f))
        // Punch-hole camera
        drawCircle(
            color = Color(0xFF0D0B21).copy(alpha = 0.85f),
            radius = 3.dp.toPx(),
            center = Offset(size.width / 2f, pad + 6.dp.toPx())
        )
        // Home gesture pill
        drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(size.width * 0.32f, size.height - pad - 5.dp.toPx()),
            size = Size(size.width * 0.36f, 2.dp.toPx()),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
    }
}

/**
 * Top-down silicon chipset package with gold pins on every edge (Hardware Chipset card).
 */
@Composable
fun ChipsetDieGraphic(
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    Box(
        modifier = modifier.size(width = 116.dp, height = 84.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pinLen = 7.dp.toPx()
            val pinW = 2.5.dp.toPx()
            for (i in 0..7) {
                val tx = pinLen + 6.dp.toPx() + i * ((size.width - (pinLen + 6.dp.toPx()) * 2) / 7f)
                drawLine(palette.amber, Offset(tx, 1.dp.toPx()), Offset(tx, pinLen), pinW, StrokeCap.Round)
                drawLine(palette.amber, Offset(tx, size.height - pinLen), Offset(tx, size.height - 1.dp.toPx()), pinW, StrokeCap.Round)
            }
            for (i in 0..4) {
                val ty = pinLen + 6.dp.toPx() + i * ((size.height - (pinLen + 6.dp.toPx()) * 2) / 4f)
                drawLine(palette.amber, Offset(1.dp.toPx(), ty), Offset(pinLen, ty), pinW, StrokeCap.Round)
                drawLine(palette.amber, Offset(size.width - pinLen, ty), Offset(size.width - 1.dp.toPx(), ty), pinW, StrokeCap.Round)
            }
            drawRoundRect(
                brush = Brush.linearGradient(listOf(palette.heroMid, palette.chassis)),
                topLeft = Offset(pinLen + 2.dp.toPx(), pinLen + 2.dp.toPx()),
                size = Size(size.width - (pinLen + 2.dp.toPx()) * 2, size.height - (pinLen + 2.dp.toPx()) * 2),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(pinLen + 2.dp.toPx(), pinLen + 2.dp.toPx()),
                size = Size(size.width - (pinLen + 2.dp.toPx()) * 2, size.height - (pinLen + 2.dp.toPx()) * 2),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(1.dp.toPx())
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            ),
            color = Color.White,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
    }
}

/**
 * 3D isometric stacked diamond GPU layers (Hardware Graphics card in Screenshot 6).
 */
@Composable
fun GpuLayersGraphic(modifier: Modifier = Modifier) {
    val palette = LocalMidnightPalette.current
    Canvas(modifier = modifier.size(width = 112.dp, height = 74.dp)) {
        val cx = size.width / 2f
        val hw = size.width * 0.44f
        val hh = 15.dp.toPx()

        fun drawPlane(cy: Float, color: Color) {
            val path = Path().apply {
                moveTo(cx, cy - hh)
                lineTo(cx + hw, cy)
                lineTo(cx, cy + hh)
                lineTo(cx - hw, cy)
                close()
            }
            drawPath(path, color.copy(alpha = 0.90f))
            drawPath(path, Color.White.copy(alpha = 0.25f), style = Stroke(1.dp.toPx()))
        }

        drawPlane(size.height * 0.72f, palette.pink)
        drawPlane(size.height * 0.48f, palette.amber)
        drawPlane(size.height * 0.24f, palette.lavender)
    }
}

/**
 * Color-coded CPU core cluster visual (P-cores in coral-pink, E-cores in emerald-green).
 */
@Composable
fun CpuClusterGraphic(
    cores: List<CpuCoreFrequency>,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    if (cores.isEmpty()) return
    val maxCap = cores.mapNotNull { it.maxKHz }.maxOrNull() ?: 1L
    val perfThreshold = (maxCap * 0.85f).toLong()
    val perfCount = cores.count { (it.maxKHz ?: 0L) >= perfThreshold && maxCap > 1L }
    val effCount = cores.size - perfCount

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            cores.forEach { core ->
                val isPerf = (core.maxKHz ?: 0L) >= perfThreshold && maxCap > 1L
                val color = if (isPerf) palette.pink else palette.green
                val ratio = if (core.currentKHz != null && core.maxKHz != null && core.maxKHz > 0L) {
                    (core.currentKHz.toFloat() / core.maxKHz.toFloat()).coerceIn(0.12f, 1f)
                } else {
                    0.25f
                }
                val blockHeight = if (isPerf) 36.dp else 26.dp

                Column(
                    modifier = Modifier.weight(if (isPerf) 1.35f else 1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(blockHeight)
                            .clip(RoundedCornerShape(8.dp))
                            .background(color.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(blockHeight * ratio)
                                .background(color)
                        )
                    }
                    Text(
                        text = "${core.coreIndex}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.inkMuted
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (perfCount > 0) {
                ClusterLegendDot(color = palette.pink, label = "$perfCount Performance")
            }
            if (effCount > 0) {
                ClusterLegendDot(color = palette.green, label = "$effCount Efficiency")
            }
        }
    }
}

@Composable
private fun ClusterLegendDot(color: Color, label: String) {
    val palette = LocalMidnightPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.inkMuted
        )
    }
}

/**
 * Analog clock illustration showing real local device time (Locale & Time card, Screenshot 5).
 */
@Composable
fun AnalogClockGraphic(modifier: Modifier = Modifier) {
    val palette = LocalMidnightPalette.current
    val cal = remember { Calendar.getInstance() }
    val hour = cal.get(Calendar.HOUR)
    val minute = cal.get(Calendar.MINUTE)
    val second = cal.get(Calendar.SECOND)

    Canvas(modifier = modifier.size(74.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        drawCircle(color = palette.chassis, radius = radius, center = center)
        drawCircle(color = palette.lavender.copy(alpha = 0.25f), radius = radius, center = center, style = Stroke(2.dp.toPx()))

        // 12 subtle hour ticks
        for (i in 0..11) {
            val deg = i * 30f - 90f
            val rad = deg * (PI / 180.0)
            val rOuter = radius - 5.dp.toPx()
            val rInner = rOuter - if (i % 3 == 0) 6.dp.toPx() else 3.dp.toPx()
            drawLine(
                color = palette.inkMuted.copy(alpha = if (i % 3 == 0) 0.8f else 0.4f),
                start = Offset(center.x + (cos(rad) * rInner).toFloat(), center.y + (sin(rad) * rInner).toFloat()),
                end = Offset(center.x + (cos(rad) * rOuter).toFloat(), center.y + (sin(rad) * rOuter).toFloat()),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Hour hand
        val hourDeg = (hour + minute / 60f) * 30f - 90f
        val hourRad = hourDeg * (PI / 180.0)
        drawLine(
            color = palette.ink,
            start = center,
            end = Offset(center.x + (cos(hourRad) * radius * 0.48f).toFloat(), center.y + (sin(hourRad) * radius * 0.48f).toFloat()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Minute hand
        val minDeg = (minute + second / 60f) * 6f - 90f
        val minRad = minDeg * (PI / 180.0)
        drawLine(
            color = palette.lavender,
            start = center,
            end = Offset(center.x + (cos(minRad) * radius * 0.68f).toFloat(), center.y + (sin(minRad) * radius * 0.68f).toFloat()),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Second hand
        val secDeg = second * 6f - 90f
        val secRad = secDeg * (PI / 180.0)
        drawLine(
            color = palette.amber,
            start = center,
            end = Offset(center.x + (cos(secRad) * radius * 0.72f).toFloat(), center.y + (sin(secRad) * radius * 0.72f).toFloat()),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawCircle(color = palette.amber, radius = 3.dp.toPx(), center = center)
    }
}

/**
 * Dual blue/pink rounded horizontal bars matching Network Detail & System Network cards.
 */
@Composable
fun NetworkDualBars(
    downFraction: Float,
    upFraction: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(AppIcons.Outlined.ArrowDownward, contentDescription = "Download", tint = palette.blue, modifier = Modifier.size(16.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(MidnightPillShape)
                    .background(palette.blue.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(downFraction.coerceIn(0.08f, 1f))
                        .height(10.dp)
                        .clip(MidnightPillShape)
                        .background(palette.blue)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(AppIcons.Outlined.ArrowUpward, contentDescription = "Upload", tint = palette.pink, modifier = Modifier.size(16.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(MidnightPillShape)
                    .background(palette.pink.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(upFraction.coerceIn(0.08f, 1f))
                        .height(10.dp)
                        .clip(MidnightPillShape)
                        .background(palette.pink)
                )
            }
        }
    }
}

/**
 * Interactive smooth waveform chart with gradient fill, pulsing tip dot,
 * and optional touch scrub crosshair + floating readout pill.
 */
@Composable
fun MidnightSparkline(
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 90.dp,
    minY: Float = 0f,
    maxY: Float? = null,
    showEndDot: Boolean = true,
    interactive: Boolean = false,
    valueFormatter: ((Float) -> String)? = null
) {
    val palette = LocalMidnightPalette.current
    val reducedMotion = rememberReducedMotionEnabled()
    val density = LocalDensity.current
    var scrubIndex by remember(values.size) { mutableStateOf<Int?>(null) }
    var chartW by remember { mutableStateOf(1f) }

    val pulseAlpha = if (showEndDot && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "tip_pulse")
        transition.animateFloat(
            initialValue = 0.65f,
            targetValue = 0.12f,
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
            label = "tip_alpha"
        ).value
    } else 0.25f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .onSizeChanged { chartW = it.width.toFloat().coerceAtLeast(1f) }
            .then(
                if (interactive && values.isNotEmpty()) {
                    Modifier
                        .pointerInput(values.size) {
                            detectTapGestures { offset ->
                                val idx = ((offset.x / size.width.toFloat()) * (values.size - 1).coerceAtLeast(1))
                                    .roundToInt()
                                    .coerceIn(0, values.lastIndex)
                                scrubIndex = if (scrubIndex == idx) null else idx
                            }
                        }
                        .pointerInput(values.size) {
                            detectHorizontalDragGestures(
                                onDragEnd = {},
                                onDragCancel = { scrubIndex = null },
                                onHorizontalDrag = { change, _ ->
                                    val idx = ((change.position.x / size.width.toFloat()) * (values.size - 1).coerceAtLeast(1))
                                        .roundToInt()
                                        .coerceIn(0, values.lastIndex)
                                    scrubIndex = idx
                                }
                            )
                        }
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            // Subtle baseline & midline
            drawLine(
                color = palette.divider,
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash
            )

            if (values.isEmpty()) return@Canvas
            val pts = if (values.size == 1) listOf(values[0], values[0]) else values
            val effectiveMax = (maxY ?: (pts.maxOrNull() ?: 1f)).coerceAtLeast(minY + 0.001f)
            val range = effectiveMax - minY
            val padY = 8.dp.toPx()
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
                    colors = listOf(color.copy(alpha = 0.34f), Color.Transparent),
                    startY = 0f,
                    endY = size.height
                )
            )
            drawPath(
                path = linePath,
                color = color,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val sel = scrubIndex?.coerceIn(0, pts.lastIndex)
            if (sel != null) {
                val sx = sel * stepX
                val snorm = ((pts[sel] - minY) / range).coerceIn(0f, 1f)
                val sy = padY + usableH * (1f - snorm)
                drawLine(color.copy(alpha = 0.45f), Offset(sx, 0f), Offset(sx, size.height), strokeWidth = 1.dp.toPx())
                drawCircle(palette.card, radius = 6.dp.toPx(), center = Offset(sx, sy))
                drawCircle(color, radius = 4.dp.toPx(), center = Offset(sx, sy))
            } else if (showEndDot) {
                val lastNorm = ((pts.last() - minY) / range).coerceIn(0f, 1f)
                val lastX = (pts.size - 1) * stepX
                val lastY = padY + usableH * (1f - lastNorm)
                drawCircle(color = color.copy(alpha = pulseAlpha), radius = 8.dp.toPx(), center = Offset(lastX, lastY))
                drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(lastX, lastY))
            }
        }

        val sel = scrubIndex?.coerceIn(0, values.lastIndex)
        if (interactive && sel != null && valueFormatter != null) {
            val frac = if (values.size <= 1) 0.5f else sel.toFloat() / values.lastIndex
            val px = (frac * chartW - with(density) { 42.dp.toPx() })
                .coerceIn(0f, (chartW - with(density) { 84.dp.toPx() }).coerceAtLeast(0f))
                .roundToInt()
            Surface(
                modifier = Modifier.offset { IntOffset(px, 0) },
                shape = MidnightPillShape,
                color = palette.cardElevated,
                border = BorderStroke(0.75.dp, color.copy(alpha = 0.6f))
            ) {
                Text(
                    text = valueFormatter(values[sel]),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.ink,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/**
 * Crisp positive/neutral check pill matching Screenshots 5 & 6 (`Yes`, `On`, `Verified`, `Locked`).
 */
@Composable
fun MidnightStatusBadge(
    text: String,
    positive: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
    val fg = if (positive) palette.green else palette.inkMuted
    Surface(
        modifier = modifier,
        shape = MidnightPillShape,
        color = fg.copy(alpha = if (positive) 0.16f else 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (positive) AppIcons.Lucide.Check else AppIcons.Lucide.X,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1
            )
        }
    }
}

enum class MidnightTab(val label: String) {
    LIVE("Live"),
    HARDWARE("Hardware"),
    SYSTEM("System")
}

/**
 * Elevated floating pill bottom bar with glass hairline rim + separate rounded-square Tools button.
 */
@Composable
fun MidnightFloatingBottomBar(
    selectedTab: MidnightTab,
    onSelectTab: (MidnightTab) -> Unit,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMidnightPalette.current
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
                .height(60.dp),
            shape = MidnightPillShape,
            color = palette.navBar,
            border = BorderStroke(0.75.dp, palette.navBorder),
            shadowElevation = if (palette.isDark) 8.dp else 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 7.dp),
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
                    val bg by animateColorAsState(
                        targetValue = if (selected) palette.navPillActive else Color.Transparent,
                        label = "nav_tab_bg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) palette.navPillOnActive else palette.navIconIdle,
                        label = "nav_tab_fg"
                    )
                    Surface(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(MidnightPillShape)
                            .clickable { onSelectTab(tab) }
                            .testTag("midnight_tab_${tab.name.lowercase()}"),
                        shape = MidnightPillShape,
                        color = bg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (selected) 18.dp else 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = fg,
                                modifier = Modifier.size(19.dp)
                            )
                            if (selected) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = fg,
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
                .size(60.dp)
                .clip(RoundedCornerShape(19.dp))
                .clickable(onClick = onActionClick)
                .testTag("midnight_tools_button"),
            shape = RoundedCornerShape(19.dp),
            color = palette.navPillActive,
            shadowElevation = if (palette.isDark) 8.dp else 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.Lucide.FileText,
                    contentDescription = "Tools & Actions",
                    tint = palette.navPillOnActive,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
