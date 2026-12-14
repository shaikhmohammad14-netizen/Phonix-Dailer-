package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val PhonixShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

object PhonixDimens {
    val PageHorizontal = 16.dp
    val SectionGap = 20.dp
    val ItemGap = 12.dp
    val CompactGap = 8.dp
    val TouchTargetMin = 48.dp
    val CardPadding = 16.dp
    val PanelPadding = 20.dp
    val FloatingDockHeight = 72.dp
    val MaxContentWidth = 600.dp
}
