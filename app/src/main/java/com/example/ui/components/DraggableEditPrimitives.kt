package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.theme.rememberReducedMotionEnabled

private val EditDashPathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)

@Composable
fun rememberEditModeWobbleDegrees(
    isEditMode: Boolean,
    isDragging: Boolean,
    maxDegrees: Float = 0.7f,
    seed: Int = 0
): Float {
    val reducedMotion = rememberReducedMotionEnabled()
    if (!isEditMode || isDragging || reducedMotion) return 0f
    val infiniteTransition = rememberInfiniteTransition(label = "launcher_wobble")
    val startDeg = if (seed % 2 == 0) -maxDegrees else maxDegrees
    val wobble by infiniteTransition.animateFloat(
        initialValue = startDeg,
        targetValue = -startDeg,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 190 + (seed % 3) * 20, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wobble_angle"
    )
    return wobble
}

fun Modifier.dashedEditBorder(
    enabled: Boolean,
    color: Color,
    cornerRadius: Dp = 18.dp,
    strokeWidth: Dp = 1.5.dp
): Modifier = if (!enabled) {
    this
} else {
    drawWithContent {
        drawContent()
        val strokePx = strokeWidth.toPx()
        val cornerPx = cornerRadius.toPx()
        drawRoundRect(
            color = color,
            cornerRadius = CornerRadius(cornerPx, cornerPx),
            style = Stroke(
                width = strokePx,
                pathEffect = EditDashPathEffect
            )
        )
    }
}

/**
 * Wraps a horizontal item (nav tab, filter chip, segmented tab, or gauge tile) so that:
 * - Long pressing outside Edit Mode enters Edit Mode with haptic feedback (home-screen feel)
 * - In Edit Mode, dragging horizontally reorders items live in-place
 */
@Composable
fun DraggableHorizontalItemBox(
    itemKey: Any,
    index: Int,
    itemCount: Int,
    isEditMode: Boolean,
    onEnterEditMode: () -> Unit,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
    spacingDp: Dp = 8.dp,
    wobbleDegrees: Float = 1.0f,
    cornerRadius: Dp = 16.dp,
    content: @Composable BoxScope.(isDragging: Boolean) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val spacingPx = with(density) { spacingDp.toPx() }

    val latestIndex by rememberUpdatedState(index)
    val latestCount by rememberUpdatedState(itemCount)
    val latestOnMove by rememberUpdatedState(onMove)
    val latestOnEnterEditMode by rememberUpdatedState(onEnterEditMode)

    var widthPx by remember { mutableIntStateOf(0) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.07f else if (isEditMode) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "h_drag_scale"
    )
    val wobble = rememberEditModeWobbleDegrees(
        isEditMode = isEditMode,
        isDragging = isDragging,
        maxDegrees = wobbleDegrees,
        seed = index
    )
    val outlineColor by animateColorAsState(
        targetValue = when {
            isDragging -> MaterialTheme.colorScheme.primary
            isEditMode -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else -> Color.Transparent
        },
        label = "h_outline_color"
    )

    val gestureModifier = if (isEditMode) {
        Modifier.pointerInput(itemKey, isEditMode) {
            detectHorizontalDragGestures(
                onDragStart = {
                    isDragging = true
                    dragOffsetX = 0f
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    dragOffsetX += dragAmount
                    val slotWidth = (widthPx.takeIf { it > 0 } ?: 120) + spacingPx
                    val threshold = slotWidth * 0.52f
                    val cur = latestIndex
                    val count = latestCount
                    if (dragOffsetX > threshold && cur < count - 1) {
                        latestOnMove(cur, cur + 1)
                        dragOffsetX -= slotWidth
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } else if (dragOffsetX < -threshold && cur > 0) {
                        latestOnMove(cur, cur - 1)
                        dragOffsetX += slotWidth
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                },
                onDragEnd = {
                    isDragging = false
                    dragOffsetX = 0f
                },
                onDragCancel = {
                    isDragging = false
                    dragOffsetX = 0f
                }
            )
        }
    } else {
        Modifier.pointerInput(itemKey, isEditMode) {
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    latestOnEnterEditMode()
                },
                onDrag = { _, _ -> }
            )
        }
    }

    val needsTransformLayer = isEditMode || isDragging || scale != 1f || wobble != 0f
    Box(
        modifier = modifier
            .zIndex(if (isDragging) 12f else 0f)
            .onSizeChanged { widthPx = it.width }
            .then(
                if (needsTransformLayer) {
                    Modifier.graphicsLayer {
                        translationX = if (isDragging) dragOffsetX else 0f
                        scaleX = scale
                        scaleY = scale
                        rotationZ = wobble
                        shadowElevation = if (isDragging) 12f else 0f
                    }
                } else {
                    Modifier
                }
            )
            .dashedEditBorder(
                enabled = isEditMode,
                color = outlineColor,
                cornerRadius = cornerRadius,
                strokeWidth = if (isDragging) 2.dp else 1.2.dp
            )
            .then(gestureModifier)
    ) {
        content(isDragging)
    }
}

/**
 * Wraps any screen card in a launcher-style free-organize container:
 * - Outside Edit Mode: transparent zero-overhead wrapper; long-press anywhere triggers Edit Mode
 * - Inside Edit Mode: adds a full-width drag grip bar (instant vertical drag), optional visibility toggle
 *   (Show/Hide), dashed primary border, subtle launcher wobble, and long-press drag anywhere on the card
 */
@Composable
fun DraggableVerticalCardSlot(
    itemKey: String,
    label: String,
    index: Int,
    itemCount: Int,
    isEditMode: Boolean,
    isVisible: Boolean = true,
    canHide: Boolean = false,
    onToggleVisibility: (() -> Unit)? = null,
    onEnterEditMode: () -> Unit,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
    spacingDp: Dp = 14.dp,
    content: @Composable () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val spacingPx = with(density) { spacingDp.toPx() }

    val latestIndex by rememberUpdatedState(index)
    val latestCount by rememberUpdatedState(itemCount)
    val latestOnMove by rememberUpdatedState(onMove)
    val latestOnEnterEditMode by rememberUpdatedState(onEnterEditMode)

    var heightPx by remember { mutableIntStateOf(0) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.025f else if (isEditMode) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "v_drag_scale"
    )
    val wobble = rememberEditModeWobbleDegrees(
        isEditMode = isEditMode,
        isDragging = isDragging,
        maxDegrees = 0.45f,
        seed = index
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isDragging -> MaterialTheme.colorScheme.primary
            isEditMode -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else -> Color.Transparent
        },
        label = "v_border_color"
    )

    fun processDelta(dragAmount: Float) {
        dragOffsetY += dragAmount
        val slotHeight = (heightPx.takeIf { it > 0 } ?: 260) + spacingPx
        val threshold = slotHeight * 0.45f
        val cur = latestIndex
        val count = latestCount
        if (dragOffsetY > threshold && cur < count - 1) {
            latestOnMove(cur, cur + 1)
            dragOffsetY -= slotHeight
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else if (dragOffsetY < -threshold && cur > 0) {
            latestOnMove(cur, cur - 1)
            dragOffsetY += slotHeight
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val cardLongPressModifier = Modifier.pointerInput(itemKey, isEditMode) {
        detectDragGesturesAfterLongPress(
            onDragStart = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                if (!isEditMode) {
                    latestOnEnterEditMode()
                } else {
                    isDragging = true
                    dragOffsetY = 0f
                }
            },
            onDrag = { change, dragAmount ->
                if (isEditMode) {
                    change.consume()
                    processDelta(dragAmount.y)
                }
            },
            onDragEnd = {
                isDragging = false
                dragOffsetY = 0f
            },
            onDragCancel = {
                isDragging = false
                dragOffsetY = 0f
            }
        )
    }

    val needsTransformLayer = isEditMode || isDragging || scale != 1f || wobble != 0f
    Column(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 16f else 0f)
            .onSizeChanged { heightPx = it.height }
            .then(
                if (needsTransformLayer) {
                    Modifier.graphicsLayer {
                        translationY = if (isDragging) dragOffsetY else 0f
                        scaleX = scale
                        scaleY = scale
                        rotationZ = wobble
                        shadowElevation = if (isDragging) 18f else 0f
                    }
                } else {
                    Modifier
                }
            )
            .then(if (isEditMode && !isVisible) Modifier.alpha(0.48f) else Modifier)
            .dashedEditBorder(
                enabled = isEditMode,
                color = borderColor,
                cornerRadius = 22.dp,
                strokeWidth = if (isDragging) 2.dp else 1.3.dp
            )
            .then(cardLongPressModifier)
    ) {
        if (isEditMode) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(itemKey) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                isDragging = true
                                dragOffsetY = 0f
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                processDelta(dragAmount)
                            },
                            onDragEnd = {
                                isDragging = false
                                dragOffsetY = 0f
                            },
                            onDragCancel = {
                                isDragging = false
                                dragOffsetY = 0f
                            }
                        )
                    }
                    .testTag("drag_handle_$itemKey"),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = if (isDragging) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    0.5.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = "Drag $label",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (onToggleVisibility != null) {
                        IconButton(
                            onClick = onToggleVisibility,
                            enabled = !isVisible || canHide,
                            modifier = Modifier.testTag("toggle_visibility_$itemKey")
                        ) {
                            Icon(
                                imageVector = if (isVisible) {
                                    Icons.Outlined.Visibility
                                } else {
                                    Icons.Outlined.VisibilityOff
                                },
                                contentDescription = if (isVisible) "Hide $label" else "Show $label",
                                tint = if (isVisible) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
        content()
    }
}
