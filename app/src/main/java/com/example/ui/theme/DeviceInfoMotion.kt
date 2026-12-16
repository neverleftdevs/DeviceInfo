package com.example.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * Centralized Material 3 motion specifications for DeviceInfo.
 * Keeps transitions crisp, cohesive, reduced-motion aware, and lightweight on mid-range devices.
 */
object DeviceInfoMotion {
    const val DURATION_FAST_MS = 150
    const val DURATION_STANDARD_MS = 220
    const val DURATION_TAB_TRANSITION_MS = 270
    const val DURATION_MEDIUM_MS = 280
    const val DURATION_COUNTER_MS = 320

    const val TAB_TRANSITION_ALPHA = 0.78f

    val StandardEasing = FastOutSlowInEasing
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    fun expandSizeSpec(): FiniteAnimationSpec<IntSize> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> snappySpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> meterSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )

    fun offsetSpec(durationMs: Int = DURATION_STANDARD_MS): FiniteAnimationSpec<IntOffset> = tween(
        durationMillis = durationMs,
        easing = EmphasizedDecelerate
    )

    fun expandEnter(reducedMotion: Boolean = false): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(DURATION_FAST_MS))
        } else {
            expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(tween(DURATION_STANDARD_MS, easing = StandardEasing))
        }

    fun expandExit(reducedMotion: Boolean = false): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(DURATION_FAST_MS))
        } else {
            shrinkVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeOut(tween(DURATION_FAST_MS, easing = StandardEasing))
        }

    fun bannerEnter(reducedMotion: Boolean = false): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(DURATION_FAST_MS))
        } else {
            expandVertically(
                animationSpec = tween(DURATION_STANDARD_MS, easing = EmphasizedDecelerate)
            ) + fadeIn(tween(DURATION_STANDARD_MS))
        }

    fun bannerExit(reducedMotion: Boolean = false): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(DURATION_FAST_MS))
        } else {
            shrinkVertically(
                animationSpec = tween(DURATION_FAST_MS, easing = EmphasizedAccelerate)
            ) + fadeOut(tween(DURATION_FAST_MS))
        }

    fun stateCrossFade(reducedMotion: Boolean = false): ContentTransform =
        if (reducedMotion) {
            fadeIn(tween(DURATION_FAST_MS)).togetherWith(fadeOut(tween(DURATION_FAST_MS)))
        } else {
            ContentTransform(
                targetContentEnter = fadeIn(tween(DURATION_STANDARD_MS, easing = EmphasizedDecelerate)) +
                    scaleIn(
                        initialScale = 0.985f,
                        animationSpec = tween(DURATION_STANDARD_MS, easing = EmphasizedDecelerate)
                    ),
                initialContentExit = fadeOut(tween(DURATION_FAST_MS, easing = EmphasizedAccelerate)),
                sizeTransform = SizeTransform(clip = false)
            )
        }

    fun iconSwapTransform(reducedMotion: Boolean = false): ContentTransform =
        if (reducedMotion) {
            fadeIn(tween(100)).togetherWith(fadeOut(tween(100)))
        } else {
            (fadeIn(tween(DURATION_FAST_MS)) +
                scaleIn(initialScale = 0.84f, animationSpec = tween(DURATION_FAST_MS)))
                .togetherWith(
                    fadeOut(tween(120)) +
                        scaleOut(targetScale = 0.84f, animationSpec = tween(120))
                )
        }

    fun directionalTabTransform(
        forward: Boolean,
        reducedMotion: Boolean = false
    ): ContentTransform =
        if (reducedMotion) {
            fadeIn(tween(DURATION_FAST_MS)).togetherWith(fadeOut(tween(DURATION_FAST_MS)))
        } else {
            val direction = if (forward) 1 else -1
            ContentTransform(
                targetContentEnter = slideInHorizontally(
                    animationSpec = tween(DURATION_STANDARD_MS, easing = EmphasizedDecelerate),
                    initialOffsetX = { (it * 0.08f * direction).toInt() }
                ) + fadeIn(tween(DURATION_STANDARD_MS)),
                initialContentExit = slideOutHorizontally(
                    animationSpec = tween(DURATION_FAST_MS, easing = EmphasizedAccelerate),
                    targetOffsetX = { -(it * 0.05f * direction).toInt() }
                ) + fadeOut(tween(DURATION_FAST_MS)),
                sizeTransform = SizeTransform(clip = false)
            )
        }

    fun tabNavigationDirection(
        fromRoute: String?,
        toRoute: String?,
        tabOrder: Map<String, Int>
    ): Int? {
        val fromIdx = tabOrder[fromRoute] ?: return null
        val toIdx = tabOrder[toRoute] ?: return null
        return (toIdx - fromIdx).coerceIn(-1, 1)
    }

    fun topLevelTabEnter(
        direction: Int,
        reducedMotion: Boolean
    ): EnterTransition {
        val shift = direction.coerceIn(-1, 1)
        return if (reducedMotion || shift == 0) {
            fadeIn(tween(DURATION_FAST_MS, easing = StandardEasing))
        } else {
            slideInHorizontally(
                animationSpec = tween(DURATION_TAB_TRANSITION_MS, easing = StandardEasing),
                initialOffsetX = { fullWidth -> fullWidth * shift }
            ) + fadeIn(
                animationSpec = tween(DURATION_TAB_TRANSITION_MS, easing = StandardEasing),
                initialAlpha = TAB_TRANSITION_ALPHA
            )
        }
    }

    fun topLevelTabExit(
        direction: Int,
        reducedMotion: Boolean
    ): ExitTransition {
        val shift = direction.coerceIn(-1, 1)
        return if (reducedMotion || shift == 0) {
            fadeOut(tween(DURATION_FAST_MS, easing = StandardEasing))
        } else {
            slideOutHorizontally(
                animationSpec = tween(DURATION_TAB_TRANSITION_MS, easing = StandardEasing),
                targetOffsetX = { fullWidth -> -fullWidth * shift }
            ) + fadeOut(
                animationSpec = tween(DURATION_TAB_TRANSITION_MS, easing = StandardEasing),
                targetAlpha = TAB_TRANSITION_ALPHA
            )
        }
    }

    fun hierarchicalEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(DURATION_FAST_MS))
        } else {
            fadeIn(tween(DURATION_MEDIUM_MS, easing = EmphasizedDecelerate)) +
                slideInHorizontally(
                    animationSpec = tween(DURATION_MEDIUM_MS, easing = EmphasizedDecelerate),
                    initialOffsetX = { (it * 0.09f).toInt() }
                )
        }

    fun hierarchicalExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(DURATION_FAST_MS))
        } else {
            fadeOut(tween(DURATION_FAST_MS, easing = EmphasizedAccelerate)) +
                slideOutHorizontally(
                    animationSpec = tween(DURATION_FAST_MS, easing = EmphasizedAccelerate),
                    targetOffsetX = { -(it * 0.045f).toInt() }
                )
        }

    fun hierarchicalPopEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(DURATION_FAST_MS))
        } else {
            fadeIn(tween(DURATION_STANDARD_MS, easing = EmphasizedDecelerate)) +
                slideInHorizontally(
                    animationSpec = tween(DURATION_STANDARD_MS, easing = EmphasizedDecelerate),
                    initialOffsetX = { -(it * 0.05f).toInt() }
                )
        }

    fun hierarchicalPopExit(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(DURATION_FAST_MS))
        } else {
            fadeOut(tween(DURATION_STANDARD_MS, easing = EmphasizedAccelerate)) +
                slideOutHorizontally(
                    animationSpec = tween(DURATION_STANDARD_MS, easing = EmphasizedAccelerate),
                    targetOffsetX = { (it * 0.09f).toInt() }
                )
        }
}

val LocalReducedMotionEnabled = staticCompositionLocalOf<Boolean?> { null }

internal fun readReducedMotionFromSettings(context: Context): Boolean =
    runCatching {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )
        scale == 0f
    }.getOrDefault(false)

@Composable
fun rememberReducedMotionEnabled(): Boolean {
    LocalReducedMotionEnabled.current?.let { return it }
    val context = LocalContext.current
    return remember(context) { readReducedMotionFromSettings(context) }
}

/**
 * Applies a subtle spring press scale on the draw layer without altering layout bounds,
 * blocking Material ripples, or triggering recomposition on press/release.
 */
fun Modifier.pressableScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.985f
): Modifier = this then PressableScaleElement(
    interactionSource = interactionSource,
    enabled = enabled,
    pressedScale = pressedScale
)

private data class PressableScaleElement(
    val interactionSource: InteractionSource,
    val enabled: Boolean,
    val pressedScale: Float
) : ModifierNodeElement<PressableScaleNode>() {
    override fun create(): PressableScaleNode = PressableScaleNode(
        interactionSource = interactionSource,
        enabled = enabled,
        pressedScale = pressedScale
    )

    override fun update(node: PressableScaleNode) {
        node.updateParams(
            newInteractionSource = interactionSource,
            newEnabled = enabled,
            newPressedScale = pressedScale
        )
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "pressableScale"
        properties["enabled"] = enabled
        properties["pressedScale"] = pressedScale
    }
}

private class PressableScaleNode(
    private var interactionSource: InteractionSource,
    private var enabled: Boolean,
    private var pressedScale: Float
) : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {

    private val scaleAnimatable = Animatable(1f)
    private var isPressed = false
    private var collectJob: Job? = null
    private var animJob: Job? = null

    override fun onAttach() {
        startCollecting()
    }

    override fun onDetach() {
        collectJob?.cancel()
        collectJob = null
        animJob?.cancel()
        animJob = null
        isPressed = false
    }

    fun updateParams(
        newInteractionSource: InteractionSource,
        newEnabled: Boolean,
        newPressedScale: Float
    ) {
        val sourceChanged = interactionSource !== newInteractionSource
        val stateChanged = enabled != newEnabled || pressedScale != newPressedScale
        interactionSource = newInteractionSource
        enabled = newEnabled
        pressedScale = newPressedScale
        if (sourceChanged && isAttached) {
            isPressed = false
            startCollecting()
        }
        if ((sourceChanged || stateChanged) && isAttached) {
            animateToCurrentTarget()
        }
    }

    private fun startCollecting() {
        collectJob?.cancel()
        collectJob = coroutineScope.launch {
            val activePresses = mutableListOf<PressInteraction.Press>()
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> activePresses.add(interaction)
                    is PressInteraction.Release -> activePresses.remove(interaction.press)
                    is PressInteraction.Cancel -> activePresses.remove(interaction.press)
                }
                val nowPressed = activePresses.isNotEmpty()
                if (nowPressed != isPressed) {
                    isPressed = nowPressed
                    animateToCurrentTarget()
                }
            }
        }
    }

    private fun animateToCurrentTarget() {
        val reducedMotion = currentValueOf(LocalReducedMotionEnabled)
            ?: readReducedMotionFromSettings(currentValueOf(LocalContext))
        val target = if (enabled && isPressed && !reducedMotion) pressedScale else 1f
        if (scaleAnimatable.targetValue == target && !scaleAnimatable.isRunning) return
        animJob?.cancel()
        animJob = coroutineScope.launch {
            if (reducedMotion) {
                scaleAnimatable.snapTo(target)
            } else {
                scaleAnimatable.animateTo(
                    targetValue = target,
                    animationSpec = DeviceInfoMotion.snappySpring()
                )
            }
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            val scale = scaleAnimatable.value
            if (scale == 1f && !scaleAnimatable.isRunning) {
                placeable.place(0, 0)
            } else {
                placeable.placeWithLayer(0, 0) {
                    scaleX = scale
                    scaleY = scale
                }
            }
        }
    }
}

@Composable
fun AnimatedExpandChevron(
    expanded: Boolean,
    contentDescription: String?,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            DeviceInfoMotion.snappySpring()
        },
        label = "expand_chevron_rotation"
    )
    Icon(
        imageVector = Icons.Rounded.ExpandMore,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
            .size(20.dp)
            .graphicsLayer { rotationZ = rotation }
    )
}

@Composable
fun AnimatedIntCounter(
    count: Int,
    style: TextStyle = LocalTextStyle.current,
    color: Color = LocalContentColor.current,
    fontWeight: FontWeight? = null,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val animatedCount by animateIntAsState(
        targetValue = count,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            tween(durationMillis = DeviceInfoMotion.DURATION_COUNTER_MS, easing = DeviceInfoMotion.EmphasizedDecelerate)
        },
        label = "animated_int_counter"
    )
    Text(
        text = animatedCount.toString(),
        style = style,
        color = color,
        fontWeight = fontWeight,
        modifier = modifier
    )
}

@Composable
fun AnimatedNumericLabel(
    text: String,
    style: TextStyle = LocalTextStyle.current,
    color: Color = LocalContentColor.current,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(tween(80)).togetherWith(fadeOut(tween(80)))
            } else {
                (fadeIn(tween(DeviceInfoMotion.DURATION_STANDARD_MS)) +
                    slideInVertically(
                        animationSpec = tween(DeviceInfoMotion.DURATION_STANDARD_MS, easing = DeviceInfoMotion.EmphasizedDecelerate),
                        initialOffsetY = { it / 4 }
                    ))
                    .togetherWith(
                        fadeOut(tween(DeviceInfoMotion.DURATION_FAST_MS)) +
                            slideOutVertically(
                                animationSpec = tween(DeviceInfoMotion.DURATION_FAST_MS),
                                targetOffsetY = { -it / 4 }
                            )
                    )
                    .using(SizeTransform(clip = false))
            }
        },
        label = "animated_numeric_label",
        modifier = modifier
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}
