package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyItemScope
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.VisibilityThreshold
import com.example.ui.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.delay

private val EditDashPathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
private val DragHandleShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
private val ZeroFloatState: State<Float> = mutableStateOf(0f)

/**
 * Shared normalized edit-mode wobble phase in [-1f, 1f], driven by a single
 * InfiniteTransition across the whole app when Edit Mode is active.
 */
private val LocalEditWobblePhase = compositionLocalOf<State<Float>> { ZeroFloatState }

@Composable
fun ProvideEditModeWobble(
    isEditMode: Boolean,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val phaseState = if (isEditMode && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "shared_launcher_wobble")
        infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 210, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shared_wobble_phase"
        )
    } else {
        ZeroFloatState
    }
    CompositionLocalProvider(LocalEditWobblePhase provides phaseState, content = content)
}

@Composable
fun rememberEditModeWobbleDegrees(
    isEditMode: Boolean,
    isDragging: Boolean,
    maxDegrees: Float = 0.7f,
    seed: Int = 0
): Float {
    val reducedMotion = rememberReducedMotionEnabled()
    if (!isEditMode || isDragging || reducedMotion) return 0f
    val phase = LocalEditWobblePhase.current.value
    val sign = if (seed % 2 == 0) 1f else -1f
    return phase * maxDegrees * sign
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

@Immutable
internal data class HorizontalSlotSpan(
    val index: Int,
    val leftPx: Float,
    val widthPx: Float
) {
    val rightPx: Float get() = leftPx + widthPx
}

@Stable
class HorizontalReorderState {
    internal var containerCoordinates: LayoutCoordinates? by mutableStateOf(null)
    internal val slotBounds = mutableStateMapOf<Any, HorizontalSlotSpan>()
    internal var activeItemKey: Any? by mutableStateOf(null)
        private set

    val isDragging: Boolean
        get() = activeItemKey != null

    internal fun updateSlot(itemKey: Any, index: Int, leftPx: Float, widthPx: Float) {
        if (widthPx <= 0f) return
        val existing = slotBounds[itemKey]
        if (existing == null ||
            existing.index != index ||
            existing.leftPx != leftPx ||
            existing.widthPx != widthPx
        ) {
            slotBounds[itemKey] = HorizontalSlotSpan(
                index = index,
                leftPx = leftPx,
                widthPx = widthPx
            )
        }
    }

    internal fun removeSlot(itemKey: Any) {
        slotBounds.remove(itemKey)
        if (activeItemKey == itemKey) {
            activeItemKey = null
        }
    }

    internal fun startDrag(itemKey: Any) {
        activeItemKey = itemKey
    }

    internal fun endDrag(itemKey: Any) {
        if (activeItemKey == itemKey) {
            activeItemKey = null
        }
    }
}

private val LocalHorizontalReorderState = compositionLocalOf<HorizontalReorderState?> { null }

@Composable
fun rememberHorizontalReorderState(): HorizontalReorderState = remember { HorizontalReorderState() }

@Composable
fun ProvideHorizontalReorderState(
    state: HorizontalReorderState = rememberHorizontalReorderState(),
    content: @Composable (HorizontalReorderState) -> Unit
) {
    CompositionLocalProvider(LocalHorizontalReorderState provides state) {
        content(state)
    }
}

fun Modifier.horizontalReorderContainer(state: HorizontalReorderState): Modifier =
    this
        .clipToBounds()
        .onGloballyPositioned { coords ->
            if (coords.isAttached) {
                state.containerCoordinates = coords
            }
        }

/**
 * Wraps a horizontal item (nav tab, filter chip, segmented tab, or gauge tile).
 * Fast-path when `!isEditMode`: zero animations, zero graphicsLayer, zero onSizeChanged overhead.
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
    if (!isEditMode) {
        val haptics = LocalHapticFeedback.current
        val latestOnEnterEditMode by rememberUpdatedState(onEnterEditMode)
        Box(
            modifier = modifier.pointerInput(itemKey) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnEnterEditMode()
                    },
                    onDrag = { _, _ -> }
                )
            }
        ) {
            content(false)
        }
        return
    }

    DraggableHorizontalItemBoxEditing(
        itemKey = itemKey,
        index = index,
        itemCount = itemCount,
        onMove = onMove,
        modifier = modifier,
        spacingDp = spacingDp,
        wobbleDegrees = wobbleDegrees,
        cornerRadius = cornerRadius,
        content = content
    )
}

@Composable
private fun DraggableHorizontalItemBoxEditing(
    itemKey: Any,
    index: Int,
    itemCount: Int,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier,
    spacingDp: Dp,
    wobbleDegrees: Float,
    cornerRadius: Dp,
    content: @Composable BoxScope.(isDragging: Boolean) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val spacingPx = with(density) { spacingDp.toPx() }
    val reducedMotion = rememberReducedMotionEnabled()
    val reorderState = LocalHorizontalReorderState.current

    val latestIndex by rememberUpdatedState(index)
    val latestCount by rememberUpdatedState(itemCount)
    val latestOnMove by rememberUpdatedState(onMove)

    var widthPx by remember(itemKey) { mutableIntStateOf(0) }
    var itemCoords by remember(itemKey) { mutableStateOf<LayoutCoordinates?>(null) }
    var slotLeftInContainer by remember(itemKey) { mutableFloatStateOf(0f) }
    var grabOffsetInItemX by remember(itemKey) { mutableFloatStateOf(0f) }
    var desiredLeftInContainer by remember(itemKey) { mutableFloatStateOf(0f) }
    var fallbackDragOffsetX by remember(itemKey) { mutableFloatStateOf(0f) }
    var isDragging by remember(itemKey) { mutableStateOf(false) }
    var pendingTargetIndex by remember(itemKey) { mutableIntStateOf(-1) }

    LaunchedEffect(index) {
        if (pendingTargetIndex != -1 && (index == pendingTargetIndex || index != pendingTargetIndex)) {
            pendingTargetIndex = -1
        }
        val coords = itemCoords
        val container = reorderState?.containerCoordinates
        if (reorderState != null && coords != null && coords.isAttached && container != null && container.isAttached) {
            val left = container.localPositionOf(coords, Offset.Zero).x
            slotLeftInContainer = left
            reorderState.updateSlot(itemKey, index, left, coords.size.width.toFloat())
        }
    }

    LaunchedEffect(pendingTargetIndex) {
        if (pendingTargetIndex != -1) {
            delay(160L)
            pendingTargetIndex = -1
        }
    }

    DisposableEffect(itemKey, reorderState) {
        onDispose {
            isDragging = false
            fallbackDragOffsetX = 0f
            pendingTargetIndex = -1
            reorderState?.removeSlot(itemKey)
        }
    }

    val scaleState = animateFloatAsState(
        targetValue = if (isDragging) 1.04f else 0.96f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "h_drag_scale"
    )
    val wobblePhaseState = LocalEditWobblePhase.current
    val sign = if (index % 2 == 0) 1f else -1f
    val outlineColor by animateColorAsState(
        targetValue = if (isDragging) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        },
        label = "h_outline_color"
    )

    // Keep pointerInput BEFORE graphicsLayer so translationX/scale/wobble never feedback into pointer positions.
    Box(
        modifier = modifier
            .zIndex(if (isDragging) 12f else 0f)
            .onSizeChanged { widthPx = it.width }
            .onGloballyPositioned { coords ->
                itemCoords = coords
                if (!coords.isAttached) return@onGloballyPositioned
                val container = reorderState?.containerCoordinates
                if (reorderState != null && container != null && container.isAttached) {
                    val left = container.localPositionOf(coords, Offset.Zero).x
                    slotLeftInContainer = left
                    reorderState.updateSlot(
                        itemKey = itemKey,
                        index = latestIndex,
                        leftPx = left,
                        widthPx = coords.size.width.toFloat()
                    )
                }
            }
            .pointerInput(itemKey, reorderState) {
                try {
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            isDragging = true
                            pendingTargetIndex = -1
                            fallbackDragOffsetX = 0f
                            val maxGrab = (widthPx.takeIf { it > 0 } ?: 1).toFloat()
                            grabOffsetInItemX = startOffset.x.coerceIn(0f, maxGrab)
                            val coords = itemCoords
                            val container = reorderState?.containerCoordinates
                            if (reorderState != null &&
                                coords != null &&
                                coords.isAttached &&
                                container != null &&
                                container.isAttached
                            ) {
                                val left = container.localPositionOf(coords, Offset.Zero).x
                                slotLeftInContainer = left
                                desiredLeftInContainer = left
                            }
                            reorderState?.startDrag(itemKey)
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val coords = itemCoords
                            val container = reorderState?.containerCoordinates
                            val cur = latestIndex
                            val count = latestCount

                            if (reorderState != null &&
                                coords != null &&
                                coords.isAttached &&
                                container != null &&
                                container.isAttached
                            ) {
                                val myWidth = (widthPx.takeIf { it > 0 } ?: coords.size.width)
                                    .toFloat()
                                    .coerceAtLeast(1f)
                                val fingerInContainerX = container.localPositionOf(coords, change.position).x
                                val rawDesiredLeft = fingerInContainerX - grabOffsetInItemX

                                val allSlots = reorderState.slotBounds.values
                                val minLeft = allSlots.minOfOrNull { it.leftPx } ?: 0f
                                val maxRight = allSlots.maxOfOrNull { it.rightPx } ?: container.size.width.toFloat()
                                val maxDesiredLeft = (maxRight - myWidth).coerceAtLeast(minLeft)
                                val clampedLeft = rawDesiredLeft.coerceIn(minLeft, maxDesiredLeft)
                                desiredLeftInContainer = clampedLeft

                                val curSlotLeft = container.localPositionOf(coords, Offset.Zero).x
                                slotLeftInContainer = curSlotLeft

                                if (pendingTargetIndex != -1 && cur != pendingTargetIndex) {
                                    return@detectHorizontalDragGestures
                                }
                                pendingTargetIndex = -1

                                val rightSlot = allSlots.firstOrNull { it.index == cur + 1 }
                                val leftSlot = allSlots.firstOrNull { it.index == cur - 1 }

                                if (cur < count - 1 && rightSlot != null && rightSlot.leftPx >= curSlotLeft) {
                                    val rightGap = (rightSlot.leftPx - (curSlotLeft + myWidth)).coerceAtLeast(0f)
                                    val rightTravel = rightSlot.widthPx + rightGap
                                    val swapThreshold = curSlotLeft + rightTravel * 0.55f
                                    if (clampedLeft > swapThreshold) {
                                        pendingTargetIndex = cur + 1
                                        latestOnMove(cur, cur + 1)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        return@detectHorizontalDragGestures
                                    }
                                }

                                if (cur > 0 && leftSlot != null && leftSlot.leftPx <= curSlotLeft) {
                                    val leftGap = (curSlotLeft - leftSlot.rightPx).coerceAtLeast(0f)
                                    val leftTravel = leftSlot.widthPx + leftGap
                                    val swapThreshold = curSlotLeft - leftTravel * 0.55f
                                    if (clampedLeft < swapThreshold) {
                                        pendingTargetIndex = cur - 1
                                        latestOnMove(cur, cur - 1)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            } else {
                                val slotWidth = (widthPx.takeIf { it > 0 } ?: 120) + spacingPx
                                val maxRight = (count - 1 - cur).coerceAtLeast(0) * slotWidth
                                val maxLeft = -(cur.coerceAtLeast(0) * slotWidth)
                                fallbackDragOffsetX = (fallbackDragOffsetX + dragAmount).coerceIn(maxLeft, maxRight)

                                if (pendingTargetIndex != -1 && cur != pendingTargetIndex) {
                                    return@detectHorizontalDragGestures
                                }
                                pendingTargetIndex = -1

                                val threshold = slotWidth * 0.55f
                                if (fallbackDragOffsetX > threshold && cur < count - 1) {
                                    pendingTargetIndex = cur + 1
                                    latestOnMove(cur, cur + 1)
                                    fallbackDragOffsetX -= slotWidth
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else if (fallbackDragOffsetX < -threshold && cur > 0) {
                                    pendingTargetIndex = cur - 1
                                    latestOnMove(cur, cur - 1)
                                    fallbackDragOffsetX += slotWidth
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        },
                        onDragEnd = {
                            isDragging = false
                            fallbackDragOffsetX = 0f
                            pendingTargetIndex = -1
                            reorderState?.endDrag(itemKey)
                        },
                        onDragCancel = {
                            isDragging = false
                            fallbackDragOffsetX = 0f
                            pendingTargetIndex = -1
                            reorderState?.endDrag(itemKey)
                        }
                    )
                } finally {
                    isDragging = false
                    fallbackDragOffsetX = 0f
                    pendingTargetIndex = -1
                    reorderState?.endDrag(itemKey)
                }
            }
            .graphicsLayer {
                translationX = if (isDragging) {
                    val container = reorderState?.containerCoordinates
                    if (reorderState != null && itemCoords != null && container != null && container.isAttached) {
                        desiredLeftInContainer - slotLeftInContainer
                    } else {
                        fallbackDragOffsetX
                    }
                } else {
                    0f
                }
                val s = scaleState.value
                scaleX = s
                scaleY = s
                rotationZ = if (isDragging || reducedMotion) 0f else wobblePhaseState.value * wobbleDegrees * sign
                shadowElevation = if (isDragging) 10f else 0f
            }
            .dashedEditBorder(
                enabled = true,
                color = outlineColor,
                cornerRadius = cornerRadius,
                strokeWidth = if (isDragging) 2.dp else 1.2.dp
            )
    ) {
        content(isDragging)
    }
}

/**
 * Wraps any screen card in a launcher-style free-organize container.
 * Fast-path when `!isEditMode`: zero animations, zero graphicsLayer, zero onSizeChanged overhead.
 */
@Composable
fun LazyItemScope.DraggableVerticalCardSlot(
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
    if (!isEditMode) {
        val haptics = LocalHapticFeedback.current
        val latestOnEnterEditMode by rememberUpdatedState(onEnterEditMode)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .pointerInput(itemKey) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnEnterEditMode()
                        },
                        onDrag = { _, _ -> }
                    )
                }
        ) {
            content()
        }
        return
    }

    DraggableVerticalCardSlotEditing(
        itemKey = itemKey,
        label = label,
        index = index,
        itemCount = itemCount,
        isVisible = isVisible,
        canHide = canHide,
        onToggleVisibility = onToggleVisibility,
        onMove = onMove,
        modifier = modifier,
        spacingDp = spacingDp,
        content = content
    )
}

@Composable
private fun LazyItemScope.DraggableVerticalCardSlotEditing(
    itemKey: String,
    label: String,
    index: Int,
    itemCount: Int,
    isVisible: Boolean,
    canHide: Boolean,
    onToggleVisibility: (() -> Unit)?,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier,
    spacingDp: Dp,
    content: @Composable () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val spacingPx = with(density) { spacingDp.toPx() }
    val reducedMotion = rememberReducedMotionEnabled()

    val latestIndex by rememberUpdatedState(index)
    val latestCount by rememberUpdatedState(itemCount)
    val latestOnMove by rememberUpdatedState(onMove)

    var heightPx by remember(itemKey) { mutableIntStateOf(0) }
    var handleHeightPx by remember(itemKey) { mutableIntStateOf(0) }
    var dragOffsetY by remember(itemKey) { mutableFloatStateOf(0f) }
    var isDragging by remember(itemKey) { mutableStateOf(false) }
    var pendingFromIndex by remember(itemKey) { mutableIntStateOf(-1) }

    LaunchedEffect(index) {
        if (pendingFromIndex != -1 && pendingFromIndex != index) {
            pendingFromIndex = -1
        }
    }

    DisposableEffect(itemKey) {
        onDispose {
            isDragging = false
            dragOffsetY = 0f
            pendingFromIndex = -1
        }
    }

    val scaleState = animateFloatAsState(
        targetValue = if (isDragging) 1.025f else 0.98f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "v_drag_scale"
    )
    val wobblePhaseState = LocalEditWobblePhase.current
    val sign = if (index % 2 == 0) 1f else -1f
    val borderColor by animateColorAsState(
        targetValue = if (isDragging) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        },
        label = "v_border_color"
    )

    fun processDelta(dragAmount: Float) {
        val slotHeight = (heightPx.takeIf { it > 0 } ?: 260) + spacingPx
        val maxDown = ((latestCount - 1 - latestIndex).coerceAtLeast(0) * slotHeight) + slotHeight * 0.45f
        val maxUp = -((latestIndex.coerceAtLeast(0) * slotHeight) + slotHeight * 0.45f)
        dragOffsetY = (dragOffsetY + dragAmount).coerceIn(maxUp, maxDown)

        val cur = latestIndex
        val count = latestCount
        if (pendingFromIndex == cur) return
        val threshold = slotHeight * 0.45f
        if (dragOffsetY > threshold && cur < count - 1) {
            pendingFromIndex = cur
            latestOnMove(cur, cur + 1)
            dragOffsetY -= slotHeight
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else if (dragOffsetY < -threshold && cur > 0) {
            pendingFromIndex = cur
            latestOnMove(cur, cur - 1)
            dragOffsetY += slotHeight
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val handleHeightDp = with(density) { (handleHeightPx.takeIf { it > 0 } ?: 96).toDp() }

    // Outer Box stays un-transformed so pointer coordinates never jump when the visual Column translates.
    // While dragging, disable LazyColumn placement animation on this item so dragOffsetY stays locked to finger.
    Box(
        modifier = modifier
            .animateItem(
                fadeInSpec = null,
                placementSpec = if (isDragging) {
                    null
                } else {
                    spring(
                        stiffness = Spring.StiffnessMediumLow,
                        visibilityThreshold = IntOffset.VisibilityThreshold
                    )
                },
                fadeOutSpec = null
            )
            .fillMaxWidth()
            .zIndex(if (isDragging) 16f else 0f)
            .onSizeChanged { heightPx = it.height }
            .pointerInput(itemKey) {
                try {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            isDragging = true
                            dragOffsetY = 0f
                            pendingFromIndex = -1
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            processDelta(dragAmount.y)
                        },
                        onDragEnd = {
                            isDragging = false
                            dragOffsetY = 0f
                            pendingFromIndex = -1
                        },
                        onDragCancel = {
                            isDragging = false
                            dragOffsetY = 0f
                            pendingFromIndex = -1
                        }
                    )
                } finally {
                    isDragging = false
                    dragOffsetY = 0f
                    pendingFromIndex = -1
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = if (isDragging) dragOffsetY else 0f
                    val s = scaleState.value
                    scaleX = s
                    scaleY = s
                    rotationZ = if (isDragging || reducedMotion) 0f else wobblePhaseState.value * 0.45f * sign
                    shadowElevation = if (isDragging) 18f else 0f
                }
                .then(if (!isVisible) Modifier.alpha(0.48f) else Modifier)
                .dashedEditBorder(
                    enabled = true,
                    color = borderColor,
                    cornerRadius = 22.dp,
                    strokeWidth = if (isDragging) 2.dp else 1.3.dp
                )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { handleHeightPx = it.height },
                shape = DragHandleShape,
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
            content()
        }

        // Un-transformed top handle drag overlay (excludes trailing visibility button)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(end = if (onToggleVisibility != null) 60.dp else 0.dp)
                .height(handleHeightDp)
                .pointerInput(itemKey) {
                    try {
                        detectVerticalDragGestures(
                            onDragStart = {
                                isDragging = true
                                dragOffsetY = 0f
                                pendingFromIndex = -1
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                processDelta(dragAmount)
                            },
                            onDragEnd = {
                                isDragging = false
                                dragOffsetY = 0f
                                pendingFromIndex = -1
                            },
                            onDragCancel = {
                                isDragging = false
                                dragOffsetY = 0f
                                pendingFromIndex = -1
                            }
                        )
                    } finally {
                        isDragging = false
                        dragOffsetY = 0f
                        pendingFromIndex = -1
                    }
                }
                .testTag("drag_handle_$itemKey")
        )
    }
}
