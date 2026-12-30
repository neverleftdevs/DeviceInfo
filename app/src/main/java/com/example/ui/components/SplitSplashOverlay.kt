package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DeviceInfoMotion
import com.example.ui.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val SplitRevealEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

private val TopHalfClipShape = GenericShape { size, _ ->
    val splitY = (size.height * 0.5f).roundToInt().toFloat()
    addRect(Rect(0f, 0f, size.width, splitY))
}

private val BottomHalfClipShape = GenericShape { size, _ ->
    val splitY = (size.height * 0.5f).roundToInt().toFloat()
    addRect(Rect(0f, splitY, size.width, size.height))
}

/**
 * Custom split-icon launch reveal using the existing DeviceInfo adaptive launcher icon layers.
 * Renders the intact icon dead-center with "neverleftdevs" directly underneath, then splits the
 * icon horizontally into two aligned halves moving in opposite vertical directions to reveal
 * the live Overview screen underneath.
 */
@Composable
fun DeviceInfoSplitSplashOverlay(
    isAppReady: Boolean,
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val latestOnFinished by rememberUpdatedState(onSplashFinished)

    val iconAlpha = remember { Animatable(0f) }
    val iconScale = remember { Animatable(0.94f) }
    val brandAlpha = remember { Animatable(0f) }
    val brandShiftDp = remember { Animatable(8f) }
    val splitProgress = remember { Animatable(0f) }
    var splitActive by remember { mutableStateOf(false) }

    LaunchedEffect(isAppReady, reducedMotion) {
        if (!isAppReady) return@LaunchedEffect

        if (reducedMotion) {
            iconAlpha.snapTo(1f)
            iconScale.snapTo(1f)
            brandAlpha.snapTo(1f)
            brandShiftDp.snapTo(0f)
            delay(80L)
            splitProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 120, easing = DeviceInfoMotion.StandardEasing)
            )
            latestOnFinished()
            return@LaunchedEffect
        }

        // Phase 1: Smooth centered appearance of the complete icon and "neverleftdevs" label
        coroutineScope {
            launch {
                iconAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 240, easing = DeviceInfoMotion.EmphasizedDecelerate)
                )
            }
            launch {
                iconScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 260, easing = DeviceInfoMotion.EmphasizedDecelerate)
                )
            }
            launch {
                delay(55L)
                brandAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 210, easing = DeviceInfoMotion.EmphasizedDecelerate)
                )
            }
            launch {
                delay(55L)
                brandShiftDp.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 220, easing = DeviceInfoMotion.EmphasizedDecelerate)
                )
            }
        }

        // Crisp settle beat so the user reads the centered mark before the horizontal split begins
        delay(95L)

        // Phase 2 & 3: Horizontal split into opposing upper/lower halves + reveal of OverviewScreen
        splitActive = true
        coroutineScope {
            launch {
                brandAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 130, easing = DeviceInfoMotion.EmphasizedAccelerate)
                )
            }
            launch {
                brandShiftDp.animateTo(
                    targetValue = 6f,
                    animationSpec = tween(durationMillis = 130, easing = DeviceInfoMotion.EmphasizedAccelerate)
                )
            }
            launch {
                splitProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 460, easing = SplitRevealEasing)
                )
            }
        }

        latestOnFinished()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = "Bonnet Splash" }
            .testTag("splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val iconSize = (minOf(maxWidth, maxHeight) * 0.25f).coerceIn(96.dp, 128.dp)
        val splitTravel = (maxHeight * 0.16f).coerceIn(104.dp, 148.dp)
        val splitTravelPx = with(density) { splitTravel.toPx() }
        val densityScale = density.density

        // Theme-aware backdrop matching light/dark starting window and Overview background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = splitProgress.value
                    alpha = if (reducedMotion) {
                        (1f - progress).coerceIn(0f, 1f)
                    } else {
                        (1f - ((progress - 0.10f) / 0.78f)).coerceIn(0f, 1f)
                    }
                }
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent()
                        }
                    }
                }
                .testTag("splash_backdrop")
        ) {
            ExpressiveHeroBloomBackdrop(
                primaryBloomColor = MaterialTheme.colorScheme.primary,
                secondaryBloomColor = MaterialTheme.colorScheme.tertiary,
                dotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.055f),
                modifier = Modifier.fillMaxSize()
            )
        }

        // Centered launcher icon: intact during Phase 1, then pixel-aligned top/bottom halves
        if (!splitActive) {
            DeviceInfoLauncherIconCard(
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        alpha = iconAlpha.value
                        val scale = iconScale.value
                        scaleX = scale
                        scaleY = scale
                    }
                    .testTag("splash_icon_whole")
            )
        } else {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        val progress = splitProgress.value
                        translationY = -(splitTravelPx * progress)
                        alpha = if (reducedMotion) {
                            (1f - progress).coerceIn(0f, 1f)
                        } else {
                            (1f - ((progress - 0.42f) / 0.58f)).coerceIn(0f, 1f)
                        }
                    }
                    .clip(TopHalfClipShape)
                    .testTag("splash_icon_top_half")
            ) {
                DeviceInfoLauncherIconCard(modifier = Modifier.fillMaxSize())
            }

            Box(
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        val progress = splitProgress.value
                        translationY = splitTravelPx * progress
                        alpha = if (reducedMotion) {
                            (1f - progress).coerceIn(0f, 1f)
                        } else {
                            (1f - ((progress - 0.42f) / 0.58f)).coerceIn(0f, 1f)
                        }
                    }
                    .clip(BottomHalfClipShape)
                    .testTag("splash_icon_bottom_half")
            ) {
                DeviceInfoLauncherIconCard(modifier = Modifier.fillMaxSize())
            }
        }

        // Brand attribution positioned strictly below the mathematically centered icon
        Text(
            text = stringResource(R.string.developer_name),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.4.sp
            ),
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (iconSize / 2) + 28.dp)
                .graphicsLayer {
                    val progress = splitProgress.value
                    alpha = if (reducedMotion) {
                        (1f - progress).coerceIn(0f, 1f)
                    } else {
                        brandAlpha.value
                    }
                    translationY = brandShiftDp.value * densityScale
                }
                .testTag("splash_brand_label")
        )
    }
}

/**
 * Renders the exact adaptive launcher icon layers (background + foreground) without altering
 * or regenerating the original asset, matching standard launcher adaptive squircle framing.
 */
@Composable
private fun DeviceInfoLauncherIconCard(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(percent = 26)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.42f
                    scaleY = 1.42f
                }
        )
    }
}
