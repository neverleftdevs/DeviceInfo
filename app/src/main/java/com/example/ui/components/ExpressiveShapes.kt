package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.rememberReducedMotionEnabled
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Material 3 Expressive parametric scalloped ("cookie") polygon shape.
 * Produces soft organic lobes without external shape dependencies.
 */
class ScallopCookieShape(
    private val lobes: Int = 8,
    private val lobeDepth: Float = 0.085f,
    private val rotationDegrees: Float = 0f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = minOf(cx, cy)
        val baseR = maxR * (1f - lobeDepth)
        val steps = lobes * 12
        val rotRad = Math.toRadians(rotationDegrees.toDouble())
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps.toDouble()) * 2.0 * PI
            val r = baseR + (maxR * lobeDepth) * cos(lobes * theta).toFloat()
            val angle = theta + rotRad
            val x = cx + r * cos(angle).toFloat()
            val y = cy + r * sin(angle).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Material 3 Expressive 4-leaf clover badge shape with soft rounded lobes.
 */
class Clover4LeafShape(
    private val lobeDepth: Float = 0.145f,
    private val rotationDegrees: Float = 45f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = minOf(cx, cy)
        val baseR = maxR * (1f - lobeDepth)
        val steps = 72
        val rotRad = Math.toRadians(rotationDegrees.toDouble())
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps.toDouble()) * 2.0 * PI
            val r = baseR + (maxR * lobeDepth) * cos(4.0 * theta).toFloat()
            val angle = theta + rotRad
            val x = cx + r * cos(angle).toFloat()
            val y = cy + r * sin(angle).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Material 3 Expressive soft starburst shape (12 gentle lobes).
 */
class SoftBurstShape(
    private val points: Int = 12,
    private val depth: Float = 0.068f,
    private val rotationDegrees: Float = 0f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = minOf(cx, cy)
        val baseR = maxR * (1f - depth)
        val steps = points * 10
        val rotRad = Math.toRadians(rotationDegrees.toDouble())
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps.toDouble()) * 2.0 * PI
            val wave = cos(points * theta).toFloat()
            val softened = sign(wave) * abs(wave).pow(0.75f)
            val r = baseR + (maxR * depth) * softened
            val angle = theta + rotRad
            val x = cx + r * cos(angle).toFloat()
            val y = cy + r * sin(angle).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Material 3 Expressive rounded dome arch shape (full pill top, soft rounded bottom).
 */
class ArchShape(
    private val bottomCornerFraction: Float = 0.22f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val topR = minOf(size.width, size.height) * 0.5f
        val bottomR = minOf(size.width, size.height) * bottomCornerFraction
        val path = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, size.width, size.height),
                    topLeft = CornerRadius(topR, topR),
                    topRight = CornerRadius(topR, topR),
                    bottomRight = CornerRadius(bottomR, bottomR),
                    bottomLeft = CornerRadius(bottomR, bottomR)
                )
            )
        }
        return Outline.Generic(path)
    }
}

/**
 * Soft squircle-rotated diamond badge shape for M3 Expressive visual variety.
 */
class PillDiamondShape(
    private val roundness: Float = 0.34f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = cx * 0.98f
        val ry = cy * 0.98f
        val n = (1.35 + roundness * 2.1).coerceIn(1.3, 3.0)
        val rot = Math.toRadians(45.0)
        val steps = 64
        for (i in 0..steps) {
            val t = (i.toDouble() / steps.toDouble()) * 2.0 * PI
            val ct = cos(t)
            val st = sin(t)
            val ux = sign(ct) * abs(ct).pow(2.0 / n) * 0.88
            val uy = sign(st) * abs(st).pow(2.0 / n) * 0.88
            val px = ux * cos(rot) - uy * sin(rot)
            val py = ux * sin(rot) + uy * cos(rot)
            val x = cx + (px * rx).toFloat()
            val y = cy + (py * ry).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Semantic Material You tonal role selector for rotating expressive bento cards,
 * badges, and feature anchors without hardcoding colors.
 */
enum class ExpressiveTone {
    PRIMARY,
    SECONDARY,
    TERTIARY,
    NEUTRAL
}

@Immutable
data class ExpressiveColorPair(
    val container: Color,
    val onContainer: Color,
    val accent: Color
)

@Composable
fun expressiveColorPair(tone: ExpressiveTone): ExpressiveColorPair {
    val scheme = MaterialTheme.colorScheme
    return when (tone) {
        ExpressiveTone.PRIMARY -> ExpressiveColorPair(
            container = scheme.primaryContainer,
            onContainer = scheme.onPrimaryContainer,
            accent = scheme.primary
        )
        ExpressiveTone.SECONDARY -> ExpressiveColorPair(
            container = scheme.secondaryContainer,
            onContainer = scheme.onSecondaryContainer,
            accent = scheme.secondary
        )
        ExpressiveTone.TERTIARY -> ExpressiveColorPair(
            container = scheme.tertiaryContainer,
            onContainer = scheme.onTertiaryContainer,
            accent = scheme.tertiary
        )
        ExpressiveTone.NEUTRAL -> ExpressiveColorPair(
            container = scheme.surfaceContainerHighest,
            onContainer = scheme.onSurface,
            accent = scheme.onSurfaceVariant
        )
    }
}

/**
 * Expressive scalloped badge container used for hero device marks, status accents,
 * and key section anchors.
 */
@Composable
fun ExpressiveCookieBadge(
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    lobes: Int = 8,
    lobeDepth: Float = 0.075f,
    rotationDegrees: Float = 12f,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = remember(lobes, lobeDepth, rotationDegrees) {
        ScallopCookieShape(lobes = lobes, lobeDepth = lobeDepth, rotationDegrees = rotationDegrees)
    }
    ExpressiveShapeBadge(
        shape = shape,
        containerColor = containerColor,
        modifier = modifier,
        size = size,
        content = content
    )
}

/**
 * Generic Material 3 Expressive shaped badge container hosting any parametric [Shape].
 */
@Composable
fun ExpressiveShapeBadge(
    shape: Shape,
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val outline = shape.createOutline(this.size, layoutDirection, this)
            if (outline is Outline.Generic) {
                drawPath(path = outline.path, color = containerColor)
                if (borderColor != null) {
                    drawPath(
                        path = outline.path,
                        color = borderColor,
                        style = Stroke(width = borderWidth.toPx())
                    )
                }
            }
        }
        content()
    }
}

/**
 * Authentic Material 3 Expressive sinusoidal wavy linear progress indicator.
 * Features a smooth active wave, quiet capsule track, gap separator, and stop dot.
 * Honors reduced-motion accessibility automatically.
 */
@Composable
fun ExpressiveWavyLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    strokeWidth: Dp = 5.dp,
    amplitude: Dp = 3.dp,
    wavelength: Dp = 26.dp,
    animateWave: Boolean = false
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val clamped = progress.coerceIn(0f, 1f)
    val phase = if (animateWave && !reducedMotion && clamped > 0.01f && clamped < 0.999f) {
        val transition = rememberInfiniteTransition(label = "m3_wavy_progress")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "m3_wavy_phase"
        )
        value
    } else {
        0f
    }

    val minHeight = maxOf(strokeWidth + amplitude * 2.4f, 14.dp)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(minHeight)
    ) {
        val strokePx = strokeWidth.toPx()
        val ampPx = amplitude.toPx().coerceAtMost((size.height - strokePx) * 0.45f)
        val waveLenPx = wavelength.toPx().coerceAtLeast(18f)
        val cy = size.height / 2f
        val startX = strokePx * 0.5f
        val endX = (size.width - strokePx * 0.5f).coerceAtLeast(startX)
        val usableWidth = (endX - startX).coerceAtLeast(1f)
        val activeEndX = startX + usableWidth * clamped
        val gapPx = if (clamped in 0.01f..0.97f) (strokePx * 1.45f) else 0f

        // Quiet remaining track
        val trackStartX = (activeEndX + gapPx).coerceAtMost(endX)
        if (clamped < 0.98f && trackStartX < endX) {
            drawLine(
                color = trackColor,
                start = Offset(trackStartX, cy),
                end = Offset(endX, cy),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
            // M3 Expressive stop indicator dot at end of track
            drawCircle(
                color = accentColor.copy(alpha = 0.72f),
                radius = strokePx * 0.48f,
                center = Offset(endX, cy)
            )
        }

        // Sinusoidal active wave
        if (clamped > 0.005f) {
            val waveWidth = (activeEndX - startX).coerceAtLeast(0f)
            if (waveWidth <= strokePx * 0.8f || clamped >= 0.999f) {
                drawLine(
                    color = accentColor,
                    start = Offset(startX, cy),
                    end = Offset(activeEndX, cy),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            } else {
                val path = Path()
                val step = 3.dp.toPx().coerceAtLeast(2f)
                var x = startX
                var first = true
                while (x <= activeEndX) {
                    val norm = ((x - startX) / waveWidth).coerceIn(0f, 1f)
                    // Gently taper amplitude at both ends for crisp joins
                    val taper = sin(norm * PI).toFloat().pow(0.45f)
                    val angle = ((x - startX) / waveLenPx) * (2.0 * PI).toFloat() - phase
                    val y = cy + sin(angle) * ampPx * taper
                    if (first) {
                        path.moveTo(x, y)
                        first = false
                    } else {
                        path.lineTo(x, y)
                    }
                    x += step
                }
                path.lineTo(activeEndX, cy)
                drawPath(
                    path = path,
                    color = accentColor,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

/**
 * Subtle geometric dot-matrix pattern drawn behind hero cards for crisp
 * hardware-utility texture inspired by neverleftdevs' minimalist design.
 */
@Composable
fun HeroDotMatrixBackdrop(
    dotColor: Color,
    modifier: Modifier = Modifier,
    spacing: Dp = 18.dp,
    dotRadius: Dp = 1.25.dp
) {
    Canvas(modifier = modifier) {
        val stepPx = spacing.toPx().coerceAtLeast(8f)
        val radiusPx = dotRadius.toPx().coerceAtLeast(1f)
        var y = stepPx * 0.5f
        while (y < size.height) {
            var x = stepPx * 0.5f
            while (x < size.width) {
                val xFactor = (x / size.width).coerceIn(0f, 1f)
                val yFactor = (1f - (y / size.height)).coerceIn(0f, 1f)
                val alpha = (0.15f + 0.85f * xFactor * yFactor).coerceIn(0f, 1f)
                drawCircle(
                    color = dotColor.copy(alpha = dotColor.alpha * alpha),
                    radius = radiusPx,
                    center = Offset(x, y)
                )
                x += stepPx
            }
            y += stepPx
        }
    }
}

/**
 * Layered Material You hero backdrop combining a soft radial tonal bloom,
 * subtle dot-matrix hardware grid, and a faint organic corner silhouette.
 */
@Composable
fun ExpressiveHeroBloomBackdrop(
    primaryBloomColor: Color = MaterialTheme.colorScheme.primary,
    secondaryBloomColor: Color = MaterialTheme.colorScheme.tertiary,
    dotColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    modifier: Modifier = Modifier
) {
    val isAmoled = LocalIsAmoledTheme.current
    val primaryAlpha = if (isAmoled) 0.12f else 0.18f
    val secondaryAlpha = if (isAmoled) 0.06f else 0.12f

    Canvas(modifier = modifier) {
        // Upper-right Material You bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryBloomColor.copy(alpha = primaryAlpha), Color.Transparent),
                center = Offset(size.width * 0.92f, size.height * 0.12f),
                radius = size.maxDimension * 0.72f
            ),
            radius = size.maxDimension * 0.72f,
            center = Offset(size.width * 0.92f, size.height * 0.12f)
        )
        // Lower-left secondary/tertiary harmony bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondaryBloomColor.copy(alpha = secondaryAlpha), Color.Transparent),
                center = Offset(size.width * 0.08f, size.height * 0.96f),
                radius = size.maxDimension * 0.56f
            ),
            radius = size.maxDimension * 0.56f,
            center = Offset(size.width * 0.08f, size.height * 0.96f)
        )

        // Subtle hardware dot-matrix grid
        val stepPx = 18.dp.toPx().coerceAtLeast(8f)
        val radiusPx = 1.25.dp.toPx().coerceAtLeast(1f)
        var y = stepPx * 0.5f
        while (y < size.height) {
            var x = stepPx * 0.5f
            while (x < size.width) {
                val xFactor = (x / size.width).coerceIn(0f, 1f)
                val yFactor = (1f - (y / size.height)).coerceIn(0f, 1f)
                val alpha = (0.14f + 0.86f * xFactor * yFactor).coerceIn(0f, 1f)
                drawCircle(
                    color = dotColor.copy(alpha = dotColor.alpha * alpha),
                    radius = radiusPx,
                    center = Offset(x, y)
                )
                x += stepPx
            }
            y += stepPx
        }
    }
}

/**
 * Shape backed by [androidx.graphics.shapes.Morph] between two [MaterialShapes]
 * [RoundedPolygon]s. Scales normalized [0,1] polygon coordinates cleanly to component bounds.
 */
data class MorphingPolygonShape(
    val morph: Morph,
    val progress: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val androidPath = android.graphics.Path()
        morph.toPath(progress = progress.coerceIn(0f, 1f), path = androidPath)
        val matrix = android.graphics.Matrix()
        matrix.setScale(size.width, size.height)
        androidPath.transform(matrix)
        return Outline.Generic(androidPath.asComposePath())
    }
}

/**
 * Badge rendered using an official Material 3 1.5.0 [MaterialShapes] [RoundedPolygon].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialShapeBadge(
    polygon: RoundedPolygon,
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    rotationDegrees: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = rotationDegrees },
        shape = polygon.toShape(),
        color = containerColor
    ) {
        Box(
            modifier = Modifier.graphicsLayer { rotationZ = -rotationDegrees },
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Expressive badge that morphs smoothly between two official [MaterialShapes]
 * polygons using [MotionScheme.expressive] spring physics when [morphed] toggles
 * (e.g., on press or active state). Respects reduced-motion settings.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MorphingMaterialShapeBadge(
    startPolygon: RoundedPolygon,
    endPolygon: RoundedPolygon,
    morphed: Boolean,
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    rotationDegrees: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val morph = remember(startPolygon, endPolygon) { Morph(startPolygon, endPolygon) }
    val progress by animateFloatAsState(
        targetValue = if (morphed) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "material_shape_morph"
    )
    val animatedRotation by animateFloatAsState(
        targetValue = if (morphed) rotationDegrees + 18f else rotationDegrees,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "material_shape_rotation"
    )
    val startShape = startPolygon.toShape()
    val endShape = endPolygon.toShape()
    val badgeShape = remember(morph, progress, startShape, endShape) {
        if (progress <= 0.001f) startShape
        else if (progress >= 0.999f) endShape
        else MorphingPolygonShape(morph, progress)
    }
    Surface(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = animatedRotation },
        shape = badgeShape,
        color = containerColor
    ) {
        Box(
            modifier = Modifier.graphicsLayer { rotationZ = -animatedRotation },
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Expressive clickable container whose rounded corner radius and subtle scale
 * morph smoothly with [MotionScheme.expressive] springs on press while keeping
 * full ripple feedback and respecting reduced-motion accessibility.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveMorphSurface(
    onClick: () -> Unit,
    color: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    restCorner: Dp = 26.dp,
    pressedCorner: Dp = 14.dp,
    border: BorderStroke? = amoledCardBorder(0.68f),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable (isPressed: Boolean) -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val isPressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (isPressed && enabled) pressedCorner else restCorner,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "morph_corner"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 0.975f else 1f,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "morph_scale"
    )
    val shape = RoundedCornerShape(corner)
    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                enabled = enabled,
                onClick = onClick
            ),
        shape = shape,
        color = color,
        border = border
    ) {
        content(isPressed && enabled)
    }
}

/**
 * Convenience namespace exposing the signature official [MaterialShapes] used
 * across Bonnet's Material 3 Expressive UI.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object BonnetMaterialShapes {
    val Cookie9 = MaterialShapes.Cookie9Sided
    val Cookie7 = MaterialShapes.Cookie7Sided
    val Cookie4 = MaterialShapes.Cookie4Sided
    val Clover4 = MaterialShapes.Clover4Leaf
    val Sunny = MaterialShapes.Sunny
    val VerySunny = MaterialShapes.VerySunny
    val SoftBurst = MaterialShapes.SoftBurst
    val Pill = MaterialShapes.Pill
    val Arch = MaterialShapes.Arch
    val Diamond = MaterialShapes.Diamond
}

