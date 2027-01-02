package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import com.example.ui.theme.LocalBeszelChartColors
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.rememberReducedMotionEnabled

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
    val chart = LocalBeszelChartColors.current
    return when (tone) {
        ExpressiveTone.PRIMARY -> ExpressiveColorPair(
            container = scheme.surfaceContainerHigh,
            onContainer = scheme.onSurface,
            accent = chart.chart1
        )
        ExpressiveTone.SECONDARY -> ExpressiveColorPair(
            container = scheme.surfaceContainerHigh,
            onContainer = scheme.onSurface,
            accent = chart.chart2
        )
        ExpressiveTone.TERTIARY -> ExpressiveColorPair(
            container = scheme.surfaceContainerHigh,
            onContainer = scheme.onSurface,
            accent = chart.chart3
        )
        ExpressiveTone.NEUTRAL -> ExpressiveColorPair(
            container = scheme.surfaceContainerHigh,
            onContainer = scheme.onSurface,
            accent = scheme.onSurfaceVariant
        )
    }
}

/**
 * Clean Beszel-styled straight progress meter (replaces sinusoidal wave bars).
 */
@Composable
fun ExpressiveWavyLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalBeszelChartColors.current.chart1,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    strokeWidth: Dp = 6.dp,
    amplitude: Dp = 0.dp,
    wavelength: Dp = 26.dp,
    animateWave: Boolean = false
) {
    val clamped = progress.coerceIn(0f, 1f)
    val barHeight = maxOf(strokeWidth, 6.dp)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
    ) {
        val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        drawRoundRect(
            color = trackColor,
            cornerRadius = radius
        )
        val fillW = (size.width * clamped).coerceIn(0f, size.width)
        if (fillW > 0f) {
            drawRoundRect(
                color = accentColor,
                size = Size(fillW, size.height),
                cornerRadius = radius
            )
        }
    }
}

@Composable
fun HeroDotMatrixBackdrop(
    dotColor: Color,
    modifier: Modifier = Modifier,
    spacing: Dp = 18.dp,
    dotRadius: Dp = 1.dp
) {
    Canvas(modifier = modifier) {
        val stepPx = spacing.toPx().coerceAtLeast(10f)
        val radiusPx = dotRadius.toPx().coerceAtLeast(0.75f)
        var y = stepPx * 0.5f
        while (y < size.height) {
            var x = stepPx * 0.5f
            while (x < size.width) {
                val xFactor = (x / size.width).coerceIn(0f, 1f)
                val yFactor = (1f - (y / size.height)).coerceIn(0f, 1f)
                drawCircle(
                    color = dotColor.copy(alpha = dotColor.alpha * 0.35f * xFactor * yFactor),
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
 * Quiet, minimal backdrop for Beszel cards (no loud multi-color radial gradients).
 */
@Composable
fun ExpressiveHeroBloomBackdrop(
    primaryBloomColor: Color = MaterialTheme.colorScheme.primary,
    secondaryBloomColor: Color = MaterialTheme.colorScheme.tertiary,
    dotColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f),
    modifier: Modifier = Modifier
) {
    // Kept intentionally ultra-subtle in Beszel's clean flat card design.
    val isAmoled = LocalIsAmoledTheme.current
    Canvas(modifier = modifier) {
        drawLine(
            color = primaryBloomColor.copy(alpha = if (isAmoled) 0.12f else 0.08f),
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = 1.dp.toPx()
        )
    }
}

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
 * Clean Beszel-styled rounded-md (`8.dp`) bordered icon container.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialShapeBadge(
    polygon: RoundedPolygon,
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    rotationDegrees: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Box(
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MorphingMaterialShapeBadge(
    startPolygon: RoundedPolygon,
    endPolygon: RoundedPolygon,
    morphed: Boolean,
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    rotationDegrees: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Box(
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Beszel-styled clickable bordered card container with crisp feedback.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveMorphSurface(
    onClick: () -> Unit,
    color: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    restCorner: Dp = 12.dp,
    pressedCorner: Dp = 10.dp,
    border: BorderStroke? = beszelCardBorder(0.72f),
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
        targetValue = if (isPressed && enabled && !reducedMotion) 0.988f else 1f,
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
