package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.navigation.MainNavDestination
import com.example.ui.theme.LocalIsAmoledTheme
import com.example.ui.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor

/**
 * Adaptive bottom navigation bar supporting both Floating pill and Standard docked modes
 * with horizontal swipe-to-scrub tab switching and a spring-animated M3 capsule indicator.
 */
@Composable
fun SwipeableBottomNavBar(
    orderedDestinations: List<MainNavDestination>,
    currentRoute: String,
    floating: Boolean,
    isEditMode: Boolean,
    onSelectTab: (String) -> Unit,
    onEnterEditMode: () -> Unit,
    onReorderTab: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAmoled = LocalIsAmoledTheme.current

    if (floating) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = if (isAmoled) {
                    MaterialTheme.colorScheme.surfaceContainerLow
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                tonalElevation = if (isAmoled) 0.dp else 4.dp,
                shadowElevation = if (isAmoled) 0.dp else 6.dp,
                border = if (isAmoled) {
                    BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f))
                } else {
                    BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                SwipeableBottomNavTrack(
                    orderedDestinations = orderedDestinations,
                    currentRoute = currentRoute,
                    floating = true,
                    isEditMode = isEditMode,
                    onSelectTab = onSelectTab,
                    onEnterEditMode = onEnterEditMode,
                    onReorderTab = onReorderTab,
                    barModifier = Modifier
                        .heightIn(min = 68.dp)
                        .padding(horizontal = 4.dp)
                )
            }
        }
    } else {
        Surface(
            color = if (isAmoled) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            tonalElevation = if (isAmoled) 0.dp else NavigationBarDefaults.Elevation,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = if (isAmoled) 0.75f else 0.45f
                    )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                ) {
                    SwipeableBottomNavTrack(
                        orderedDestinations = orderedDestinations,
                        currentRoute = currentRoute,
                        floating = false,
                        isEditMode = isEditMode,
                        onSelectTab = onSelectTab,
                        onEnterEditMode = onEnterEditMode,
                        onReorderTab = onReorderTab,
                        barModifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeableBottomNavTrack(
    orderedDestinations: List<MainNavDestination>,
    currentRoute: String,
    floating: Boolean,
    isEditMode: Boolean,
    onSelectTab: (String) -> Unit,
    onEnterEditMode: () -> Unit,
    onReorderTab: (fromIndex: Int, toIndex: Int) -> Unit,
    barModifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val haptics = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val selectedIndex = orderedDestinations
        .indexOfFirst { it.route == currentRoute }
        .coerceAtLeast(0)

    val latestDestinations by rememberUpdatedState(orderedDestinations)
    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val latestIsEditMode by rememberUpdatedState(isEditMode)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)
    val latestReducedMotion by rememberUpdatedState(reducedMotion)

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubHoveredIndex by remember { mutableIntStateOf(-1) }
    val indicatorIndex = remember { Animatable(selectedIndex.toFloat()) }

    LaunchedEffect(selectedIndex, isScrubbing, reducedMotion, isEditMode) {
        if (!isScrubbing) {
            val target = selectedIndex.toFloat()
            if (reducedMotion) {
                indicatorIndex.snapTo(target)
            } else {
                indicatorIndex.animateTo(
                    targetValue = target,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    LaunchedEffect(isEditMode) {
        if (isEditMode && isScrubbing) {
            isScrubbing = false
            scrubHoveredIndex = -1
        }
    }

    val pillScaleX by animateFloatAsState(
        targetValue = if (isScrubbing && !reducedMotion) 1.05f else 1f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)
        },
        label = "nav_pill_scale_x"
    )
    val pillScaleY by animateFloatAsState(
        targetValue = if (isScrubbing && !reducedMotion) 1.06f else 1f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)
        },
        label = "nav_pill_scale_y"
    )
    val indicatorFillColor by animateColorAsState(
        targetValue = if (isEditMode) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        label = "nav_pill_fill_color"
    )
    val scrubStrokeColor = MaterialTheme.colorScheme.primary.copy(
        alpha = if (isScrubbing) 0.34f else 0f
    )

    ProvideHorizontalReorderState { reorderState ->
        fun computeScrubMetrics(fingerX: Float): Pair<Float, Int> {
            val count = latestDestinations.size.coerceAtLeast(1)
            val slots = reorderState.slotBounds.values.sortedBy { it.index }
            if (slots.size == count) {
                val centers = slots.map { it.leftPx + it.widthPx / 2f }
                val continuous = when {
                    count == 1 || fingerX <= centers.first() -> 0f
                    fingerX >= centers.last() -> (count - 1).toFloat()
                    else -> {
                        var resolved = 0f
                        for (i in 0 until centers.lastIndex) {
                            val c0 = centers[i]
                            val c1 = centers[i + 1]
                            if (fingerX <= c1) {
                                val span = (c1 - c0).coerceAtLeast(1f)
                                resolved = i + ((fingerX - c0) / span).coerceIn(0f, 1f)
                                break
                            }
                        }
                        resolved
                    }
                }
                val nearest = centers.indices.minByOrNull { abs(fingerX - centers[it]) } ?: 0
                return continuous.coerceIn(0f, (count - 1).toFloat()) to nearest
            }
            val safeWidth = trackWidthPx.coerceAtLeast(1f)
            val slotW = safeWidth / count.toFloat()
            val continuous = ((fingerX / slotW) - 0.5f).coerceIn(0f, (count - 1).toFloat())
            val nearest = (fingerX / slotW).toInt().coerceIn(0, count - 1)
            return continuous to nearest
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { trackWidthPx = it.width.toFloat() }
                .pointerInput(reorderState) {
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        if (latestIsEditMode || latestDestinations.size <= 1) {
                            return@awaitEachGesture
                        }

                        val downX = down.position.x
                        val downY = down.position.y
                        val downTime = down.uptimeMillis
                        val touchSlop = viewConfiguration.touchSlop
                        var scrubbing = false
                        var maxAbsDx = 0f

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null) {
                                if (scrubbing) {
                                    isScrubbing = false
                                    scrubHoveredIndex = -1
                                }
                                break
                            }

                            if (!change.pressed) {
                                if (scrubbing) {
                                    change.consume()
                                    val fingerX = change.position.x
                                    val totalDx = fingerX - downX
                                    val elapsed = change.uptimeMillis - downTime
                                    val (_, slotAtRelease) = computeScrubMetrics(fingerX)
                                    val count = latestDestinations.size
                                    val avgSlotW = (trackWidthPx / count.coerceAtLeast(1)).coerceAtLeast(1f)

                                    val finalIndex = if (
                                        slotAtRelease == latestSelectedIndex &&
                                        maxAbsDx < avgSlotW * 0.65f &&
                                        abs(totalDx) > touchSlop * 1.35f &&
                                        elapsed < 340L
                                    ) {
                                        val step = if (totalDx > 0f) 1 else -1
                                        (latestSelectedIndex + step).coerceIn(0, latestDestinations.lastIndex)
                                    } else {
                                        slotAtRelease.coerceIn(0, latestDestinations.lastIndex)
                                    }

                                    isScrubbing = false
                                    scrubHoveredIndex = -1

                                    val targetDest = latestDestinations.getOrNull(finalIndex)
                                    if (targetDest != null) {
                                        latestOnSelectTab(targetDest.route)
                                    }
                                }
                                break
                            }

                            if (latestIsEditMode || (!scrubbing && change.isConsumed)) {
                                if (scrubbing) {
                                    isScrubbing = false
                                    scrubHoveredIndex = -1
                                }
                                break
                            }

                            val dx = change.position.x - downX
                            val dy = change.position.y - downY
                            maxAbsDx = maxOf(maxAbsDx, abs(dx))

                            if (!scrubbing) {
                                if (abs(dy) > touchSlop && abs(dy) > abs(dx) * 1.25f) {
                                    break
                                }
                                if (abs(dx) > touchSlop * 0.55f && abs(dx) >= abs(dy) * 0.75f) {
                                    scrubbing = true
                                    isScrubbing = true
                                    change.consume()
                                    val (continuous, hovered) = computeScrubMetrics(change.position.x)
                                    scrubHoveredIndex = hovered
                                    if (!latestReducedMotion && hovered != latestSelectedIndex) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    coroutineScope.launch {
                                        indicatorIndex.snapTo(continuous)
                                    }
                                }
                            } else {
                                change.consume()
                                val (continuous, hovered) = computeScrubMetrics(change.position.x)
                                if (hovered != scrubHoveredIndex) {
                                    scrubHoveredIndex = hovered
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                coroutineScope.launch {
                                    indicatorIndex.snapTo(continuous)
                                }
                            }
                        }
                    }
                }
                .drawBehind {
                    val count = orderedDestinations.size
                    if (count == 0 || size.width <= 0f || size.height <= 0f) return@drawBehind

                    val slots = reorderState.slotBounds.values.sortedBy { it.index }
                    val clampedIdx = indicatorIndex.value.coerceIn(0f, (count - 1).toFloat())
                    val lower = floor(clampedIdx).toInt().coerceIn(0, count - 1)
                    val upper = (lower + 1).coerceIn(0, count - 1)
                    val fraction = clampedIdx - lower

                    val slotLeft: Float
                    val slotWidth: Float
                    if (slots.size == count) {
                        slotLeft = lerp(slots[lower].leftPx, slots[upper].leftPx, fraction)
                        slotWidth = lerp(slots[lower].widthPx, slots[upper].widthPx, fraction)
                    } else {
                        val fallbackWidth = size.width / count.toFloat()
                        slotLeft = clampedIdx * fallbackWidth
                        slotWidth = fallbackWidth
                    }

                    val horizontalInset = 4.dp.toPx()
                    val verticalInset = if (floating) 6.dp.toPx() else 8.dp.toPx()
                    val pillWidth = ((slotWidth - horizontalInset * 2f) * pillScaleX)
                        .coerceIn(24.dp.toPx().coerceAtMost(size.width), (size.width - horizontalInset * 2f).coerceAtLeast(1f))
                    val pillHeight = ((size.height - verticalInset * 2f) * pillScaleY)
                        .coerceIn(24.dp.toPx().coerceAtMost(size.height), size.height)

                    val centerX = slotLeft + slotWidth / 2f
                    val centerY = size.height / 2f
                    val pillTopLeft = Offset(
                        x = (centerX - pillWidth / 2f).coerceIn(horizontalInset, (size.width - pillWidth - horizontalInset).coerceAtLeast(horizontalInset)),
                        y = (centerY - pillHeight / 2f).coerceIn(0f, (size.height - pillHeight).coerceAtLeast(0f))
                    )
                    val cornerRadius = CornerRadius(
                        x = if (floating) 24.dp.toPx() else 22.dp.toPx(),
                        y = if (floating) 24.dp.toPx() else 22.dp.toPx()
                    )

                    drawRoundRect(
                        color = indicatorFillColor,
                        topLeft = pillTopLeft,
                        size = Size(pillWidth, pillHeight),
                        cornerRadius = cornerRadius
                    )

                    if (scrubStrokeColor.alpha > 0f) {
                        drawRoundRect(
                            color = scrubStrokeColor,
                            topLeft = pillTopLeft,
                            size = Size(pillWidth, pillHeight),
                            cornerRadius = cornerRadius,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
        ) {
            NavigationBar(
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets(0, 0, 0, 0),
                modifier = barModifier
                    .horizontalReorderContainer(reorderState)
                    .testTag("main_bottom_navigation_bar")
            ) {
                orderedDestinations.forEachIndexed { index, dest ->
                    val isSemanticallySelected = currentRoute == dest.route
                    val isVisuallyHighlighted = if (isScrubbing && scrubHoveredIndex in orderedDestinations.indices) {
                        index == scrubHoveredIndex
                    } else {
                        isSemanticallySelected
                    }
                    key(dest.route) {
                        DraggableHorizontalItemBox(
                            itemKey = "nav_${dest.route}",
                            index = index,
                            itemCount = orderedDestinations.size,
                            isEditMode = isEditMode,
                            onEnterEditMode = onEnterEditMode,
                            onMove = onReorderTab,
                            spacingDp = 0.dp,
                            wobbleDegrees = 1.4f,
                            cornerRadius = if (floating) 22.dp else 16.dp,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 1.dp, vertical = 2.dp)
                                .testTag("nav_drag_slot_${dest.route}")
                        ) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                val iconTint = if (isVisuallyHighlighted) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                val labelColor = if (isVisuallyHighlighted) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                NavigationBarItem(
                                    selected = isSemanticallySelected,
                                    onClick = { onSelectTab(dest.route) },
                                    alwaysShowLabel = true,
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = iconTint,
                                        selectedTextColor = labelColor,
                                        indicatorColor = Color.Transparent,
                                        unselectedIconColor = iconTint,
                                        unselectedTextColor = labelColor
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = if (isVisuallyHighlighted) {
                                                dest.selectedIcon
                                            } else {
                                                dest.unselectedIcon
                                            },
                                            contentDescription = dest.title
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.navLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${dest.route}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
