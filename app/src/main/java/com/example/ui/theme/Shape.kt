package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

// Soft-rounded Midnight Indigo geometry inspired by the reference UI:
// 22-24.dp cards, 16-18.dp floating buttons/tiles, 12.dp chips, pill nav bars.
val DeviceInfoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

object BeszelRadius {
    val Card = 22.dp
    val Control = 14.dp
    val Inner = 12.dp
    val Small = 8.dp
    val Meter = 6.dp
    val Pill = 999.dp
}

object ExpressiveGroupShapes {
    val Single: Shape = RoundedCornerShape(22.dp)
    val Top: Shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    val Middle: Shape = RoundedCornerShape(6.dp)
    val Bottom: Shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 22.dp, bottomEnd = 22.dp)

    fun forIndex(index: Int, count: Int): Shape = when {
        count <= 1 -> Single
        index == 0 -> Top
        index >= count - 1 -> Bottom
        else -> Middle
    }
}

object ExpressiveCornerTokens {
    val Hero = 26.dp
    val Card = 22.dp
    val Tile = 18.dp
    val TilePressed = 14.dp
    val Chip = 12.dp
    val ChipPressed = 10.dp
}
