package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.input.pointer.PointerEventPass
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
import com.example.ui.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.example.ui.theme.AppIcons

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

    internal fun syncIndex(itemKey: Any, index: Int) {
        val existing = slotBounds[itemKey] ?: return
        if (existing.index != index) {
            slotBounds[itemKey] = existing.copy(index = index)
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

@Immutable
internal data class VerticalSlotSpan(
    val index: Int,
    val topPx: Float,
    val heightPx: Float
) {
    val bottomPx: Float get() = topPx + heightPx
}

@Stable
class VerticalReorderState(
    internal val listState: LazyListState? = null
) {
    internal var containerCoordinates: LayoutCoordinates? by mutableStateOf(null)
    internal val slotBounds = mutableStateMapOf<Any, VerticalSlotSpan>()
    internal var activeItemKey: Any? by mutableStateOf(null)
        private set
    internal var pendingScrollAnchor: Pair<Int, Int>? by mutableStateOf(null)

    val isDragging: Boolean
        get() = activeItemKey != null

    internal fun updateSlot(itemKey: Any, index: Int, topPx: Float, heightPx: Float) {
        if (heightPx <= 0f) return
        val existing = slotBounds[itemKey]
        if (existing == null ||
            existing.index != index ||
            existing.topPx != topPx ||
            existing.heightPx != heightPx
        ) {
            slotBounds[itemKey] = VerticalSlotSpan(
                index = index,
                topPx = topPx,
                heightPx = heightPx
            )
        }
    }

    internal fun syncIndex(itemKey: Any, index: Int) {
        val existing = slotBounds[itemKey] ?: return
        if (existing.index != index) {
            slotBounds[itemKey] = existing.copy(index = index)
        }
    }

    internal fun removeSlot(itemKey: Any) {
        slotBounds.remove(itemKey)
        if (activeItemKey == itemKey) {
            activeItemKey = null
        }
    }

    internal fun captureScrollAnchorIfNeeded(fromIndex: Int, toIndex: Int) {
        val state = listState ?: return
        if (state.firstVisibleItemIndex == 0 && minOf(fromIndex, toIndex) == 0) {
            pendingScrollAnchor = 0 to state.firstVisibleItemScrollOffset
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

private val LocalVerticalReorderState = compositionLocalOf<VerticalReorderState?> { null }

@Composable
fun ProvideVerticalReorderState(
    listState: LazyListState? = null,
    content: @Composable (VerticalReorderState) -> Unit
) {
    val state = remember(listState) { VerticalReorderState(listState) }
    CompositionLocalProvider(LocalVerticalReorderState provides state) {
        content(state)
    }
}

fun Modifier.verticalReorderContainer(state: VerticalReorderState): Modifier =
    this.onGloballyPositioned { coords ->
        if (coords.isAttached) {
            state.containerCoordinates = coords
        }
    }

/**
 * Wraps a horizontal item (nav tab, filter chip, segmented tab, or gauge tile).
 * Keeps a unified outer container across `!isEditMode` and `isEditMode` so long-pressing
 * transitions seamlessly into 1:1 finger-tracked dragging without lifting the finger.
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
    val reducedMotion = rememberReducedMotionEnabled()
    val reorderState = LocalHorizontalReorderState.current
    val coroutineScope = rememberCoroutineScope()

    val latestIndex by rememberUpdatedState(index)
    val latestCount by rememberUpdatedState(itemCount)
    val latestIsEditMode by rememberUpdatedState(isEditMode)
    val latestOnEnterEditMode by rememberUpdatedState(onEnterEditMode)
    val latestOnMove by rememberUpdatedState(onMove)

    var widthPx by remember(itemKey) { mutableIntStateOf(0) }
    var itemCoords by remember(itemKey) { mutableStateOf<LayoutCoordinates?>(null) }
    var slotLeftInContainer by remember(itemKey) { mutableFloatStateOf(0f) }
    var previousSlotLeft by remember(itemKey) { mutableFloatStateOf(Float.NaN) }
    var grabOffsetInItemX by remember(itemKey) { mutableFloatStateOf(0f) }
    var desiredLeftInContainer by remember(itemKey) { mutableFloatStateOf(0f) }
    var fallbackDragOffsetX by remember(itemKey) { mutableFloatStateOf(0f) }
    var isDragging by remember(itemKey) { mutableStateOf(false) }
    var pendingTargetIndex by remember(itemKey) { mutableIntStateOf(-1) }
    val neighborSlideX = remember(itemKey) { Animatable(0f) }

    SideEffect {
        reorderState?.syncIndex(itemKey, index)
    }

    LaunchedEffect(index) {
        if (pendingTargetIndex != -1) {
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
            delay(140L)
            pendingTargetIndex = -1
        }
    }

    LaunchedEffect(isEditMode) {
        if (!isEditMode && neighborSlideX.value != 0f) {
            neighborSlideX.snapTo(0f)
        }
        if (!isEditMode) {
            previousSlotLeft = Float.NaN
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

    val scaleState = if (isEditMode || isDragging) {
        animateFloatAsState(
            targetValue = if (isDragging) 1.04f else 0.96f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "h_drag_scale"
        )
    } else {
        null
    }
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

    // Keep pointerInput BEFORE graphicsLayer so translationX/scale/wobble never distort pointer coords.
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
                    if (!isDragging &&
                        latestIsEditMode &&
                        reorderState.isDragging &&
                        !reducedMotion &&
                        !previousSlotLeft.isNaN()
                    ) {
                        val shift = previousSlotLeft - left
                        if (abs(shift) > 1.5f) {
                            coroutineScope.launch {
                                neighborSlideX.snapTo(neighborSlideX.value + shift)
                                neighborSlideX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                    previousSlotLeft = left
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
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val coordsAtDown = itemCoords
                        val containerAtDown = reorderState?.containerCoordinates
                        val measuredWidth = (widthPx.takeIf { it > 0 } ?: coordsAtDown?.size?.width ?: 1).toFloat()
                        val initialGrabX = down.position.x.coerceIn(0f, measuredWidth)
                        val startContainerPos = if (coordsAtDown != null &&
                            coordsAtDown.isAttached &&
                            containerAtDown != null &&
                            containerAtDown.isAttached
                        ) {
                            containerAtDown.localPositionOf(coordsAtDown, down.position)
                        } else {
                            null
                        }

                        var dragStarted = false
                        var prevLocalX = down.position.x

                        if (!latestIsEditMode) {
                            val longPress = awaitLongPressOrCancellation(down.id)
                                ?: return@awaitEachGesture
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnEnterEditMode()
                            dragStarted = true
                            isDragging = true
                            pendingTargetIndex = -1
                            fallbackDragOffsetX = 0f
                            grabOffsetInItemX = initialGrabX
                            prevLocalX = longPress.position.x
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
                            longPress.consume()
                        }

                        val touchSlop = viewConfiguration.touchSlop
                        while (true) {
                            val pass = if (dragStarted) PointerEventPass.Initial else PointerEventPass.Main
                            val event = awaitPointerEvent(pass)
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null) break
                            if (!change.pressed) {
                                if (dragStarted) {
                                    change.consume()
                                }
                                break
                            }
                            if (!dragStarted && change.isConsumed) {
                                break
                            }

                            val coords = itemCoords
                            val container = reorderState?.containerCoordinates

                            if (!dragStarted) {
                                val curContainerPos = if (coords != null &&
                                    coords.isAttached &&
                                    container != null &&
                                    container.isAttached
                                ) {
                                    container.localPositionOf(coords, change.position)
                                } else {
                                    null
                                }
                                val totalDx = if (curContainerPos != null && startContainerPos != null) {
                                    curContainerPos.x - startContainerPos.x
                                } else {
                                    change.position.x - down.position.x
                                }
                                val totalDy = if (curContainerPos != null && startContainerPos != null) {
                                    curContainerPos.y - startContainerPos.y
                                } else {
                                    change.position.y - down.position.y
                                }

                                // Yield to vertical list scrolling only if the swipe is clearly vertical
                                if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx) * 1.25f) {
                                    break
                                }

                                if (abs(totalDx) > touchSlop * 0.55f && abs(totalDx) >= abs(totalDy) * 0.75f) {
                                    dragStarted = true
                                    isDragging = true
                                    pendingTargetIndex = -1
                                    fallbackDragOffsetX = 0f
                                    grabOffsetInItemX = initialGrabX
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
                                } else {
                                    prevLocalX = change.position.x
                                    continue
                                }
                            }

                            val stepDeltaX = change.position.x - prevLocalX
                            prevLocalX = change.position.x
                            change.consume()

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
                                val curSlotLeft = container.localPositionOf(coords, Offset.Zero).x
                                slotLeftInContainer = curSlotLeft
                                reorderState.updateSlot(itemKey, cur, curSlotLeft, myWidth)

                                val allSlots = reorderState.slotBounds.values
                                val minLeft = allSlots.minOfOrNull { it.leftPx } ?: 0f
                                val maxRight = allSlots.maxOfOrNull { it.rightPx } ?: container.size.width.toFloat()
                                val maxDesiredLeft = (maxRight - myWidth).coerceAtLeast(minLeft)
                                val clampedLeft = (fingerInContainerX - grabOffsetInItemX).coerceIn(minLeft, maxDesiredLeft)
                                desiredLeftInContainer = clampedLeft

                                if (pendingTargetIndex != -1 && cur != pendingTargetIndex) {
                                    continue
                                }
                                pendingTargetIndex = -1

                                val rightSlot = allSlots
                                    .filter { it.index == cur + 1 && it.leftPx >= curSlotLeft - 2f }
                                    .minByOrNull { it.leftPx }
                                val leftSlot = allSlots
                                    .filter { it.index == cur - 1 && it.leftPx <= curSlotLeft + 2f }
                                    .maxByOrNull { it.leftPx }

                                if (cur < count - 1 && rightSlot != null) {
                                    val rightCenter = rightSlot.leftPx + rightSlot.widthPx * 0.5f
                                    if (clampedLeft + myWidth > rightCenter + 4f) {
                                        pendingTargetIndex = cur + 1
                                        latestOnMove(cur, cur + 1)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        continue
                                    }
                                }

                                if (cur > 0 && leftSlot != null) {
                                    val leftCenter = leftSlot.leftPx + leftSlot.widthPx * 0.5f
                                    if (clampedLeft < leftCenter - 4f) {
                                        pendingTargetIndex = cur - 1
                                        latestOnMove(cur, cur - 1)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            } else {
                                val slotWidth = (widthPx.takeIf { it > 0 } ?: 120) + spacingPx
                                val maxRight = (count - 1 - cur).coerceAtLeast(0) * slotWidth
                                val maxLeft = -(cur.coerceAtLeast(0) * slotWidth)
                                fallbackDragOffsetX = (fallbackDragOffsetX + stepDeltaX).coerceIn(maxLeft, maxRight)

                                if (pendingTargetIndex != -1 && cur != pendingTargetIndex) {
                                    continue
                                }
                                pendingTargetIndex = -1

                                val threshold = slotWidth * 0.52f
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
                        }

                        isDragging = false
                        fallbackDragOffsetX = 0f
                        pendingTargetIndex = -1
                        reorderState?.endDrag(itemKey)
                    }
                } finally {
                    isDragging = false
                    fallbackDragOffsetX = 0f
                    pendingTargetIndex = -1
                    reorderState?.endDrag(itemKey)
                }
            }
            .then(
                if (isEditMode || isDragging) {
                    Modifier
                        .graphicsLayer {
                            translationX = if (isDragging) {
                                val coords = itemCoords
                                val container = reorderState?.containerCoordinates
                                if (reorderState != null &&
                                    coords != null &&
                                    coords.isAttached &&
                                    container != null &&
                                    container.isAttached
                                ) {
                                    desiredLeftInContainer - slotLeftInContainer
                                } else {
                                    fallbackDragOffsetX
                                }
                            } else {
                                neighborSlideX.value
                            }
                            val s = scaleState?.value ?: 1f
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
                } else {
                    Modifier
                }
            )
    ) {
        content(isDragging)
    }
}

/**
 * Wraps a vertical item inside a non-lazy Column (such as NavigationRail).
 * Keeps a unified outer container across `!isEditMode` and `isEditMode` so long-pressing
 * transitions seamlessly into 1:1 finger-tracked vertical dragging without lifting the finger.
 */
@Composable
fun DraggableVerticalItemBox(
    itemKey: Any,
    index: Int,
    itemCount: Int,
    isEditMode: Boolean,
    onEnterEditMode: () -> Unit,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
    spacingDp: Dp = 4.dp,
    wobbleDegrees: Float = 1.1f,
    cornerRadius: Dp = 16.dp,
    content: @Composable BoxScope.(isDragging: Boolean) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val spacingPx = with(density) { spacingDp.toPx() }
    val reducedMotion = rememberReducedMotionEnabled()
    val reorderState = LocalVerticalReorderState.current
    val coroutineScope = rememberCoroutineScope()

    val latestIndex by rememberUpdatedState(index)
    val latestCount by rememberUpdatedState(itemCount)
    val latestIsEditMode by rememberUpdatedState(isEditMode)
    val latestOnEnterEditMode by rememberUpdatedState(onEnterEditMode)
    val latestOnMove by rememberUpdatedState(onMove)

    var heightPx by remember(itemKey) { mutableIntStateOf(0) }
    var itemCoords by remember(itemKey) { mutableStateOf<LayoutCoordinates?>(null) }
    var slotTopInContainer by remember(itemKey) { mutableFloatStateOf(0f) }
    var previousSlotTop by remember(itemKey) { mutableFloatStateOf(Float.NaN) }
    var grabOffsetInItemY by remember(itemKey) { mutableFloatStateOf(0f) }
    var desiredTopInContainer by remember(itemKey) { mutableFloatStateOf(0f) }
    var fallbackDragOffsetY by remember(itemKey) { mutableFloatStateOf(0f) }
    var isDragging by remember(itemKey) { mutableStateOf(false) }
    var pendingTargetIndex by remember(itemKey) { mutableIntStateOf(-1) }
    val neighborSlideY = remember(itemKey) { Animatable(0f) }

    SideEffect {
        reorderState?.syncIndex(itemKey, index)
    }

    LaunchedEffect(index) {
        if (pendingTargetIndex != -1) {
            pendingTargetIndex = -1
        }
        val coords = itemCoords
        val container = reorderState?.containerCoordinates
        if (reorderState != null && coords != null && coords.isAttached && container != null && container.isAttached) {
            val top = container.localPositionOf(coords, Offset.Zero).y
            slotTopInContainer = top
            reorderState.updateSlot(itemKey, index, top, coords.size.height.toFloat())
        }
    }

    LaunchedEffect(pendingTargetIndex) {
        if (pendingTargetIndex != -1) {
            delay(140L)
            pendingTargetIndex = -1
        }
    }

    LaunchedEffect(isEditMode) {
        if (!isEditMode && neighborSlideY.value != 0f) {
            neighborSlideY.snapTo(0f)
        }
        if (!isEditMode) {
            previousSlotTop = Float.NaN
        }
    }

    DisposableEffect(itemKey, reorderState) {
        onDispose {
            isDragging = false
            fallbackDragOffsetY = 0f
            pendingTargetIndex = -1
            reorderState?.removeSlot(itemKey)
        }
    }

    val scaleState = if (isEditMode || isDragging) {
        animateFloatAsState(
            targetValue = if (isDragging) 1.04f else 0.96f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "v_item_drag_scale"
        )
    } else {
        null
    }
    val wobblePhaseState = LocalEditWobblePhase.current
    val sign = if (index % 2 == 0) 1f else -1f
    val outlineColor by animateColorAsState(
        targetValue = if (isDragging) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        },
        label = "v_item_outline_color"
    )

    Box(
        modifier = modifier
            .zIndex(if (isDragging) 12f else 0f)
            .onSizeChanged { heightPx = it.height }
            .onGloballyPositioned { coords ->
                itemCoords = coords
                if (!coords.isAttached) return@onGloballyPositioned
                val container = reorderState?.containerCoordinates
                if (reorderState != null && container != null && container.isAttached) {
                    val top = container.localPositionOf(coords, Offset.Zero).y
                    if (!isDragging &&
                        latestIsEditMode &&
                        reorderState.isDragging &&
                        !reducedMotion &&
                        !previousSlotTop.isNaN()
                    ) {
                        val shift = previousSlotTop - top
                        if (abs(shift) > 1.5f) {
                            coroutineScope.launch {
                                neighborSlideY.snapTo(neighborSlideY.value + shift)
                                neighborSlideY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                    previousSlotTop = top
                    slotTopInContainer = top
                    reorderState.updateSlot(
                        itemKey = itemKey,
                        index = latestIndex,
                        topPx = top,
                        heightPx = coords.size.height.toFloat()
                    )
                }
            }
            .pointerInput(itemKey, reorderState) {
                try {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val coordsAtDown = itemCoords
                        val containerAtDown = reorderState?.containerCoordinates
                        val measuredHeight = (heightPx.takeIf { it > 0 } ?: coordsAtDown?.size?.height ?: 1).toFloat()
                        val initialGrabY = down.position.y.coerceIn(0f, measuredHeight)
                        val startContainerPos = if (coordsAtDown != null &&
                            coordsAtDown.isAttached &&
                            containerAtDown != null &&
                            containerAtDown.isAttached
                        ) {
                            containerAtDown.localPositionOf(coordsAtDown, down.position)
                        } else {
                            null
                        }

                        var dragStarted = false
                        var prevLocalY = down.position.y

                        if (!latestIsEditMode) {
                            val longPress = awaitLongPressOrCancellation(down.id)
                                ?: return@awaitEachGesture
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnEnterEditMode()
                            dragStarted = true
                            isDragging = true
                            pendingTargetIndex = -1
                            fallbackDragOffsetY = 0f
                            grabOffsetInItemY = initialGrabY
                            prevLocalY = longPress.position.y
                            val coords = itemCoords
                            val container = reorderState?.containerCoordinates
                            if (reorderState != null &&
                                coords != null &&
                                coords.isAttached &&
                                container != null &&
                                container.isAttached
                            ) {
                                val top = container.localPositionOf(coords, Offset.Zero).y
                                slotTopInContainer = top
                                desiredTopInContainer = top
                            }
                            reorderState?.startDrag(itemKey)
                            longPress.consume()
                        }

                        val touchSlop = viewConfiguration.touchSlop
                        while (true) {
                            val pass = if (dragStarted) PointerEventPass.Initial else PointerEventPass.Main
                            val event = awaitPointerEvent(pass)
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null) break
                            if (!change.pressed) {
                                if (dragStarted) change.consume()
                                break
                            }
                            if (!dragStarted && change.isConsumed) break

                            val coords = itemCoords
                            val container = reorderState?.containerCoordinates

                            if (!dragStarted) {
                                val curContainerPos = if (coords != null &&
                                    coords.isAttached &&
                                    container != null &&
                                    container.isAttached
                                ) {
                                    container.localPositionOf(coords, change.position)
                                } else {
                                    null
                                }
                                val totalDy = if (curContainerPos != null && startContainerPos != null) {
                                    curContainerPos.y - startContainerPos.y
                                } else {
                                    change.position.y - down.position.y
                                }
                                val totalDx = if (curContainerPos != null && startContainerPos != null) {
                                    curContainerPos.x - startContainerPos.x
                                } else {
                                    change.position.x - down.position.x
                                }

                                if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy) * 1.25f) {
                                    break
                                }

                                if (abs(totalDy) > touchSlop * 0.55f && abs(totalDy) >= abs(totalDx) * 0.75f) {
                                    dragStarted = true
                                    isDragging = true
                                    pendingTargetIndex = -1
                                    fallbackDragOffsetY = 0f
                                    grabOffsetInItemY = initialGrabY
                                    if (reorderState != null &&
                                        coords != null &&
                                        coords.isAttached &&
                                        container != null &&
                                        container.isAttached
                                    ) {
                                        val top = container.localPositionOf(coords, Offset.Zero).y
                                        slotTopInContainer = top
                                        desiredTopInContainer = top
                                    }
                                    reorderState?.startDrag(itemKey)
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else {
                                    prevLocalY = change.position.y
                                    continue
                                }
                            }

                            val stepDeltaY = change.position.y - prevLocalY
                            prevLocalY = change.position.y
                            change.consume()

                            val cur = latestIndex
                            val count = latestCount

                            if (reorderState != null &&
                                coords != null &&
                                coords.isAttached &&
                                container != null &&
                                container.isAttached
                            ) {
                                val myHeight = (heightPx.takeIf { it > 0 } ?: coords.size.height)
                                    .toFloat()
                                    .coerceAtLeast(1f)
                                val fingerInContainerY = container.localPositionOf(coords, change.position).y
                                val curSlotTop = container.localPositionOf(coords, Offset.Zero).y
                                slotTopInContainer = curSlotTop
                                reorderState.updateSlot(itemKey, cur, curSlotTop, myHeight)

                                val allSlots = reorderState.slotBounds.values
                                val minTop = allSlots.minOfOrNull { it.topPx } ?: 0f
                                val maxBottom = allSlots.maxOfOrNull { it.bottomPx } ?: container.size.height.toFloat()
                                val maxDesiredTop = (maxBottom - myHeight).coerceAtLeast(minTop)
                                val clampedTop = (fingerInContainerY - grabOffsetInItemY).coerceIn(minTop, maxDesiredTop)
                                desiredTopInContainer = clampedTop

                                if (pendingTargetIndex != -1 && cur != pendingTargetIndex) {
                                    continue
                                }
                                pendingTargetIndex = -1

                                val belowSlot = allSlots
                                    .filter { it.index == cur + 1 && it.topPx >= curSlotTop - 2f }
                                    .minByOrNull { it.topPx }
                                val aboveSlot = allSlots
                                    .filter { it.index == cur - 1 && it.topPx <= curSlotTop + 2f }
                                    .maxByOrNull { it.topPx }

                                if (cur < count - 1 && belowSlot != null) {
                                    val belowCenter = belowSlot.topPx + belowSlot.heightPx * 0.5f
                                    if (clampedTop + myHeight > belowCenter + 4f) {
                                        pendingTargetIndex = cur + 1
                                        latestOnMove(cur, cur + 1)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        continue
                                    }
                                }

                                if (cur > 0 && aboveSlot != null) {
                                    val aboveCenter = aboveSlot.topPx + aboveSlot.heightPx * 0.5f
                                    if (clampedTop < aboveCenter - 4f) {
                                        pendingTargetIndex = cur - 1
                                        latestOnMove(cur, cur - 1)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            } else {
                                val slotHeight = (heightPx.takeIf { it > 0 } ?: 110) + spacingPx
                                val maxDown = (count - 1 - cur).coerceAtLeast(0) * slotHeight
                                val maxUp = -(cur.coerceAtLeast(0) * slotHeight)
                                fallbackDragOffsetY = (fallbackDragOffsetY + stepDeltaY).coerceIn(maxUp, maxDown)

                                if (pendingTargetIndex != -1 && cur != pendingTargetIndex) {
                                    continue
                                }
                                pendingTargetIndex = -1

                                val threshold = slotHeight * 0.52f
                                if (fallbackDragOffsetY > threshold && cur < count - 1) {
                                    pendingTargetIndex = cur + 1
                                    latestOnMove(cur, cur + 1)
                                    fallbackDragOffsetY -= slotHeight
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else if (fallbackDragOffsetY < -threshold && cur > 0) {
                                    pendingTargetIndex = cur - 1
                                    latestOnMove(cur, cur - 1)
                                    fallbackDragOffsetY += slotHeight
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }

                        isDragging = false
                        fallbackDragOffsetY = 0f
                        pendingTargetIndex = -1
                        reorderState?.endDrag(itemKey)
                    }
                } finally {
                    isDragging = false
                    fallbackDragOffsetY = 0f
                    pendingTargetIndex = -1
                    reorderState?.endDrag(itemKey)
                }
            }
            .then(
                if (isEditMode || isDragging) {
                    Modifier
                        .graphicsLayer {
                            translationY = if (isDragging) {
                                val coords = itemCoords
                                val container = reorderState?.containerCoordinates
                                if (reorderState != null &&
                                    coords != null &&
                                    coords.isAttached &&
                                    container != null &&
                                    container.isAttached
                                ) {
                                    desiredTopInContainer - slotTopInContainer
                                } else {
                                    fallbackDragOffsetY
                                }
                            } else {
                                neighborSlideY.value
                            }
                            val s = scaleState?.value ?: 1f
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
                } else {
                    Modifier
                }
            )
    ) {
        content(isDragging)
    }
}

/**
 * Wraps any screen card in a launcher-style free-organize container.
 * Uses VerticalReorderState when available so cards track the finger 1:1 regardless
 * of differing card heights or LazyColumn scroll anchoring.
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
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val spacingPx = with(density) { spacingDp.toPx() }
    val reducedMotion = rememberReducedMotionEnabled()
    val reorderState = LocalVerticalReorderState.current

    val latestIndex by rememberUpdatedState(index)
    val latestCount by rememberUpdatedState(itemCount)
    val latestIsEditMode by rememberUpdatedState(isEditMode)
    val latestOnEnterEditMode by rememberUpdatedState(onEnterEditMode)
    val latestOnMove by rememberUpdatedState(onMove)

    var heightPx by remember(itemKey) { mutableIntStateOf(0) }
    var handleHeightPx by remember(itemKey) { mutableIntStateOf(0) }
    var itemCoords by remember(itemKey) { mutableStateOf<LayoutCoordinates?>(null) }
    var slotTopInContainer by remember(itemKey) { mutableFloatStateOf(0f) }
    var grabOffsetInItemY by remember(itemKey) { mutableFloatStateOf(0f) }
    var desiredTopInContainer by remember(itemKey) { mutableFloatStateOf(0f) }
    var fallbackDragOffsetY by remember(itemKey) { mutableFloatStateOf(0f) }
    var isDragging by remember(itemKey) { mutableStateOf(false) }
    var pendingTargetIndex by remember(itemKey) { mutableIntStateOf(-1) }

    SideEffect {
        reorderState?.syncIndex(itemKey, index)
    }

    LaunchedEffect(index) {
        if (pendingTargetIndex != -1) {
            pendingTargetIndex = -1
        }
        val anchor = reorderState?.pendingScrollAnchor
        if (anchor != null) {
            reorderState.pendingScrollAnchor = null
            reorderState.listState?.scrollToItem(anchor.first, anchor.second)
        }
        val coords = itemCoords
        val container = reorderState?.containerCoordinates
        if (reorderState != null && coords != null && coords.isAttached && container != null && container.isAttached) {
            val top = container.localPositionOf(coords, Offset.Zero).y
            slotTopInContainer = top
            reorderState.updateSlot(itemKey, index, top, coords.size.height.toFloat())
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
            fallbackDragOffsetY = 0f
            pendingTargetIndex = -1
            reorderState?.removeSlot(itemKey)
        }
    }

    val scaleState = if (isEditMode || isDragging) {
        animateFloatAsState(
            targetValue = if (isDragging) 1.025f else 0.98f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "v_drag_scale"
        )
    } else {
        null
    }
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

    fun startVerticalDragSession(initialGrabY: Float) {
        isDragging = true
        pendingTargetIndex = -1
        fallbackDragOffsetY = 0f
        grabOffsetInItemY = initialGrabY
        val coords = itemCoords
        val container = reorderState?.containerCoordinates
        if (reorderState != null &&
            coords != null &&
            coords.isAttached &&
            container != null &&
            container.isAttached
        ) {
            val top = container.localPositionOf(coords, Offset.Zero).y
            slotTopInContainer = top
            desiredTopInContainer = top
        }
        reorderState?.startDrag(itemKey)
    }

    fun endVerticalDragSession() {
        isDragging = false
        fallbackDragOffsetY = 0f
        pendingTargetIndex = -1
        reorderState?.endDrag(itemKey)
    }

    fun processVerticalPosition(localPosY: Float, stepDeltaY: Float) {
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
            val myHeight = (heightPx.takeIf { it > 0 } ?: coords.size.height)
                .toFloat()
                .coerceAtLeast(1f)
            val fingerInContainerY = container.localPositionOf(coords, Offset(0f, localPosY)).y
            val curSlotTop = container.localPositionOf(coords, Offset.Zero).y
            slotTopInContainer = curSlotTop
            reorderState.updateSlot(itemKey, cur, curSlotTop, myHeight)

            val allSlots = reorderState.slotBounds.values
            val viewportHeight = container.size.height.toFloat().coerceAtLeast(myHeight)
            val slotsMinTop = allSlots.minOfOrNull { it.topPx } ?: 0f
            val minTop = if (cur > 0) minOf(slotsMinTop, -myHeight * 0.35f) else slotsMinTop.coerceAtLeast(0f)
            val slotsMaxBottom = allSlots.maxOfOrNull { it.bottomPx } ?: viewportHeight
            val effectiveMaxBottom = if (cur < count - 1) {
                maxOf(slotsMaxBottom, viewportHeight + myHeight * 0.35f)
            } else {
                slotsMaxBottom
            }
            val maxDesiredTop = (effectiveMaxBottom - myHeight).coerceAtLeast(minTop)
            val clampedTop = (fingerInContainerY - grabOffsetInItemY).coerceIn(minTop, maxDesiredTop)
            desiredTopInContainer = clampedTop

            if (pendingTargetIndex != -1 && cur != pendingTargetIndex) {
                return
            }
            pendingTargetIndex = -1

            val belowSlot = allSlots
                .filter { it.index == cur + 1 && it.topPx >= curSlotTop - 4f }
                .minByOrNull { it.topPx }
            val aboveSlot = allSlots
                .filter { it.index == cur - 1 && it.topPx <= curSlotTop + 4f }
                .maxByOrNull { it.topPx }

            if (cur < count - 1) {
                val moveDown = if (belowSlot != null) {
                    val belowCenter = belowSlot.topPx + belowSlot.heightPx * 0.5f
                    clampedTop + myHeight > belowCenter + 6f
                } else {
                    clampedTop > curSlotTop + myHeight * 0.4f
                }
                if (moveDown) {
                    pendingTargetIndex = cur + 1
                    reorderState.captureScrollAnchorIfNeeded(cur, cur + 1)
                    latestOnMove(cur, cur + 1)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    return
                }
            }

            if (cur > 0) {
                val moveUp = if (aboveSlot != null) {
                    val aboveCenter = aboveSlot.topPx + aboveSlot.heightPx * 0.5f
                    clampedTop < aboveCenter - 6f
                } else {
                    clampedTop < curSlotTop - myHeight * 0.4f
                }
                if (moveUp) {
                    pendingTargetIndex = cur - 1
                    reorderState.captureScrollAnchorIfNeeded(cur, cur - 1)
                    latestOnMove(cur, cur - 1)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
        } else {
            val slotHeight = (heightPx.takeIf { it > 0 } ?: 260) + spacingPx
            val maxDown = ((count - 1 - cur).coerceAtLeast(0) * slotHeight) + slotHeight * 0.45f
            val maxUp = -((cur.coerceAtLeast(0) * slotHeight) + slotHeight * 0.45f)
            fallbackDragOffsetY = (fallbackDragOffsetY + stepDeltaY).coerceIn(maxUp, maxDown)

            if (pendingTargetIndex != -1 && cur != pendingTargetIndex) {
                return
            }
            pendingTargetIndex = -1

            val threshold = slotHeight * 0.45f
            if (fallbackDragOffsetY > threshold && cur < count - 1) {
                pendingTargetIndex = cur + 1
                latestOnMove(cur, cur + 1)
                fallbackDragOffsetY -= slotHeight
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } else if (fallbackDragOffsetY < -threshold && cur > 0) {
                pendingTargetIndex = cur - 1
                latestOnMove(cur, cur - 1)
                fallbackDragOffsetY += slotHeight
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    val handleHeightDp = with(density) { (handleHeightPx.takeIf { it > 0 } ?: 96).toDp() }

    // Outer Box stays un-transformed so pointer coordinates never jump when the visual Column translates.
    Box(
        modifier = modifier
            .then(
                if (isEditMode) {
                    Modifier.animateItem(
                        fadeInSpec = null,
                        placementSpec = if (isDragging || reducedMotion) {
                            null
                        } else {
                            spring(
                                stiffness = Spring.StiffnessMediumLow,
                                visibilityThreshold = IntOffset.VisibilityThreshold
                            )
                        },
                        fadeOutSpec = null
                    )
                } else {
                    Modifier
                }
            )
            .fillMaxWidth()
            .zIndex(if (isDragging) 16f else 0f)
            .onSizeChanged { heightPx = it.height }
            .onGloballyPositioned { coords ->
                itemCoords = coords
                if (!coords.isAttached) return@onGloballyPositioned
                val container = reorderState?.containerCoordinates
                if (reorderState != null && container != null && container.isAttached) {
                    val top = container.localPositionOf(coords, Offset.Zero).y
                    slotTopInContainer = top
                    reorderState.updateSlot(
                        itemKey = itemKey,
                        index = latestIndex,
                        topPx = top,
                        heightPx = coords.size.height.toFloat()
                    )
                }
            }
            .pointerInput(itemKey, reorderState) {
                try {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val maxGrab = (heightPx.takeIf { it > 0 } ?: itemCoords?.size?.height ?: 1).toFloat()
                        val initialGrabY = down.position.y.coerceIn(0f, maxGrab)
                        val longPress = awaitLongPressOrCancellation(down.id)
                            ?: return@awaitEachGesture

                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (!latestIsEditMode) {
                            latestOnEnterEditMode()
                        }
                        startVerticalDragSession(initialGrabY)
                        longPress.consume()

                        var prevLocalY = longPress.position.y
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null) break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val stepDeltaY = change.position.y - prevLocalY
                            prevLocalY = change.position.y
                            change.consume()
                            processVerticalPosition(change.position.y, stepDeltaY)
                        }
                        endVerticalDragSession()
                    }
                } finally {
                    endVerticalDragSession()
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isEditMode || isDragging) {
                        Modifier
                            .graphicsLayer {
                                translationY = if (isDragging) {
                                    val coords = itemCoords
                                    val container = reorderState?.containerCoordinates
                                    if (reorderState != null &&
                                        coords != null &&
                                        coords.isAttached &&
                                        container != null &&
                                        container.isAttached
                                    ) {
                                        desiredTopInContainer - slotTopInContainer
                                    } else {
                                        fallbackDragOffsetY
                                    }
                                } else {
                                    0f
                                }
                                val s = scaleState?.value ?: 1f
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
                    } else {
                        Modifier
                    }
                )
        ) {
            if (isEditMode) {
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
                                imageVector = AppIcons.Rounded.DragIndicator,
                                contentDescription = "Drag $label",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = AppIcons.Rounded.DragHandle,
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
                                        AppIcons.Outlined.Visibility
                                    } else {
                                        AppIcons.Outlined.VisibilityOff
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

        if (isEditMode) {
            // Immediate drag handle overlay (tracks finger 1:1 with zero long-press delay)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(end = if (onToggleVisibility != null) 60.dp else 0.dp)
                    .height(handleHeightDp)
                    .pointerInput(itemKey, reorderState) {
                        try {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val maxGrab = (heightPx.takeIf { it > 0 } ?: itemCoords?.size?.height ?: 1).toFloat()
                                val initialGrabY = down.position.y.coerceIn(0f, maxGrab)
                                val touchSlop = viewConfiguration.touchSlop
                                val startContainerPos = itemCoords?.let { coords ->
                                    val container = reorderState?.containerCoordinates
                                    if (coords.isAttached && container != null && container.isAttached) {
                                        container.localPositionOf(coords, down.position)
                                    } else null
                                }

                                var dragStarted = false
                                var prevLocalY = down.position.y

                                while (true) {
                                    val pass = if (dragStarted) PointerEventPass.Initial else PointerEventPass.Main
                                    val event = awaitPointerEvent(pass)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                    if (change == null) break
                                    if (!change.pressed) {
                                        if (dragStarted) change.consume()
                                        break
                                    }
                                    if (!dragStarted && change.isConsumed) break

                                    if (!dragStarted) {
                                        val coords = itemCoords
                                        val container = reorderState?.containerCoordinates
                                        val curContainerPos = if (coords != null &&
                                            coords.isAttached &&
                                            container != null &&
                                            container.isAttached
                                        ) {
                                            container.localPositionOf(coords, change.position)
                                        } else null
                                        val totalDy = if (curContainerPos != null && startContainerPos != null) {
                                            curContainerPos.y - startContainerPos.y
                                        } else {
                                            change.position.y - down.position.y
                                        }
                                        val totalDx = if (curContainerPos != null && startContainerPos != null) {
                                            curContainerPos.x - startContainerPos.x
                                        } else {
                                            change.position.x - down.position.x
                                        }

                                        if (abs(totalDy) > touchSlop * 0.45f && abs(totalDy) >= abs(totalDx) * 0.65f) {
                                            dragStarted = true
                                            startVerticalDragSession(initialGrabY)
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        } else {
                                            prevLocalY = change.position.y
                                            continue
                                        }
                                    }

                                    val stepDeltaY = change.position.y - prevLocalY
                                    prevLocalY = change.position.y
                                    change.consume()
                                    processVerticalPosition(change.position.y, stepDeltaY)
                                }

                                endVerticalDragSession()
                            }
                        } finally {
                            endVerticalDragSession()
                        }
                    }
                    .testTag("drag_handle_$itemKey")
            )
        }
    }
}
