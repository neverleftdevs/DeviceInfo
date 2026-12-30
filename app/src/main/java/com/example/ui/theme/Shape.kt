package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val DeviceInfoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/**
 * Material 3 Expressive grouped-list container shapes.
 * Outer edges curve generously (20dp) while inner adjacent edges tighten (6dp)
 * to create crisp rhythmic stacks without noisy horizontal dividers.
 */
object ExpressiveGroupShapes {
    val Single: Shape = RoundedCornerShape(20.dp)
    val Top: Shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    val Middle: Shape = RoundedCornerShape(6.dp)
    val Bottom: Shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)

    fun forIndex(index: Int, count: Int): Shape = when {
        count <= 1 -> Single
        index == 0 -> Top
        index >= count - 1 -> Bottom
        else -> Middle
    }
}

/**
 * Corner radius tokens for Material 3 Expressive hero containers and
 * press-triggered corner morphing.
 */
object ExpressiveCornerTokens {
    val Hero = 32.dp
    val Card = 26.dp
    val Tile = 24.dp
    val TilePressed = 14.dp
    val Chip = 18.dp
    val ChipPressed = 10.dp
}

