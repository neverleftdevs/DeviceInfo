package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

// Exact Beszel geometry from index.css (--radius: 0.8rem ≈ 12.8px)
// Card (rounded-lg) = 12.dp, Navbar / TabsList / Button / Input (rounded-md) = 10.dp,
// Active Tab / Badge / Tooltip (rounded-sm) = 6.dp, Meter bar = 4.dp
val DeviceInfoShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

object BeszelRadius {
    val Card = 12.dp
    val Control = 10.dp
    val Inner = 8.dp
    val Small = 6.dp
    val Meter = 4.dp
    val Pill = 999.dp
}

/**
 * Crisp Beszel grouped container shapes.
 */
object ExpressiveGroupShapes {
    val Single: Shape = RoundedCornerShape(12.dp)
    val Top: Shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
    val Middle: Shape = RoundedCornerShape(0.dp)
    val Bottom: Shape = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 12.dp, bottomEnd = 12.dp)

    fun forIndex(index: Int, count: Int): Shape = when {
        count <= 1 -> Single
        index == 0 -> Top
        index >= count - 1 -> Bottom
        else -> Middle
    }
}

/**
 * Corner radius tokens aligned 1:1 with Beszel's shadcn/Tailwind scale.
 */
object ExpressiveCornerTokens {
    val Hero = 12.dp
    val Card = 12.dp
    val Tile = 10.dp
    val TilePressed = 10.dp
    val Chip = 6.dp
    val ChipPressed = 6.dp
}
