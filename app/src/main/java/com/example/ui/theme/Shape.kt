package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

// Beszel geometry: --radius: 0.8rem (~12.dp) for cards/panels,
// 8.dp (rounded-md) for inputs/tabs/buttons, 6.dp (rounded-sm) for active triggers.
val DeviceInfoShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

/**
 * Beszel-styled grouped list container shapes.
 * Clean 12.dp outer container corners with subtle 2.dp/4.dp inner radii.
 */
object ExpressiveGroupShapes {
    val Single: Shape = RoundedCornerShape(12.dp)
    val Top: Shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
    val Middle: Shape = RoundedCornerShape(2.dp)
    val Bottom: Shape = RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp, bottomStart = 12.dp, bottomEnd = 12.dp)

    fun forIndex(index: Int, count: Int): Shape = when {
        count <= 1 -> Single
        index == 0 -> Top
        index >= count - 1 -> Bottom
        else -> Middle
    }
}

/**
 * Corner radius tokens calibrated to Beszel's crisp shadcn/Tailwind aesthetic.
 */
object ExpressiveCornerTokens {
    val Hero = 12.dp
    val Card = 12.dp
    val Tile = 10.dp
    val TilePressed = 8.dp
    val Chip = 8.dp
    val ChipPressed = 6.dp
}
