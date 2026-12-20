package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.rememberReducedMotionEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Material 3 Expressive refresh toggle with parametric shape morphing:
 * - Rests as a crisp circle (subtle container on press).
 * - On tap or while refreshing, springs smoothly into an 8-lobe scalloped M3 cookie/burst
 *   container that slowly rotates while the inner refresh glyph spins.
 * - Keeps a full 48.dp interactive touch target and respects reduced-motion settings.
 */
@Composable
fun ExpressiveMorphRefreshButton(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Track tap impulses so fast refreshes still show the full morph + spin animation
    var tapImpulseCount by remember { mutableIntStateOf(0) }
    val impulseAnim = remember { Animatable(0f) }
    val spinImpulseAnim = remember { Animatable(0f) }

    LaunchedEffect(tapImpulseCount, reducedMotion) {
        if (tapImpulseCount == 0 || reducedMotion) return@LaunchedEffect
        impulseAnim.snapTo(1f)
        impulseAnim.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = 0.58f,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    LaunchedEffect(tapImpulseCount, reducedMotion) {
        if (tapImpulseCount == 0 || reducedMotion) return@LaunchedEffect
        spinImpulseAnim.snapTo(0f)
        spinImpulseAnim.animateTo(
            targetValue = 360f,
            animationSpec = tween(
                durationMillis = 520,
                easing = DeviceInfoMotion.EmphasizedDecelerate
            )
        )
    }

    val morphTarget = when {
        reducedMotion -> 0f
        isRefreshing -> 1f
        isPressed -> 0.55f
        else -> 0f
    }
    val baseMorph by animateFloatAsState(
        targetValue = morphTarget,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            spring(
                dampingRatio = 0.52f,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "refresh_shape_morph"
    )
    val morphAmount = maxOf(baseMorph, impulseAnim.value).coerceIn(0f, 1.15f)

    val containerScale by animateFloatAsState(
        targetValue = when {
            reducedMotion -> 1f
            isRefreshing -> 1.06f
            isPressed -> 0.90f
            else -> 1f
        },
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            spring(
                dampingRatio = 0.55f,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "refresh_container_scale"
    )

    val containerColor by animateColorAsState(
        targetValue = when {
            isRefreshing -> MaterialTheme.colorScheme.primaryContainer
            isPressed || impulseAnim.value > 0.15f -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0f)
        },
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else DeviceInfoMotion.DURATION_FAST_MS
        ),
        label = "refresh_container_color"
    )

    val iconTint by animateColorAsState(
        targetValue = when {
            isRefreshing -> MaterialTheme.colorScheme.onPrimaryContainer
            isPressed || impulseAnim.value > 0.15f -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else DeviceInfoMotion.DURATION_FAST_MS
        ),
        label = "refresh_icon_tint"
    )

    val continuousIconRotation: Float
    val continuousShapeRotation: Float
    if (isRefreshing && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "refresh_active_spin")
        val iconRot by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "refresh_icon_rotation"
        )
        val shapeRot by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "refresh_shape_rotation"
        )
        continuousIconRotation = iconRot
        continuousShapeRotation = shapeRot
    } else {
        continuousIconRotation = 0f
        continuousShapeRotation = 0f
    }

    val shapePath = remember { Path() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                enabled = !isRefreshing,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 24.dp),
                onClick = {
                    tapImpulseCount++
                    onRefresh()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                    scaleX = containerScale
                    scaleY = containerScale
                    rotationZ = continuousShapeRotation
                }
        ) {
            if (containerColor.alpha > 0.01f) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val baseRadius = (minOf(size.width, size.height) / 2f) * (1f - 0.11f * morphAmount.coerceAtMost(1f))
                val lobeDepth = 0.145f * morphAmount
                val lobes = 8
                val steps = 64

                shapePath.reset()
                for (i in 0..steps) {
                    val theta = (i.toDouble() / steps.toDouble()) * 2.0 * PI
                    val wave = cos(lobes * theta)
                    val radius = baseRadius * (1.0 + lobeDepth * wave)
                    val x = cx + (radius * cos(theta)).toFloat()
                    val y = cy + (radius * sin(theta)).toFloat()
                    if (i == 0) {
                        shapePath.moveTo(x, y)
                    } else {
                        shapePath.lineTo(x, y)
                    }
                }
                shapePath.close()
                drawPath(path = shapePath, color = containerColor)
            }
        }

        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    rotationZ = if (isRefreshing) continuousIconRotation else spinImpulseAnim.value
                }
        )
    }
}
