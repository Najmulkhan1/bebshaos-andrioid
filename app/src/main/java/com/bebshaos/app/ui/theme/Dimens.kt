package com.bebshaos.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** 4-point spacing scale. Screen edges use [screen]; gaps between cards use [md]. */
object BsSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val screen = 16.dp
}

/** Corner radii. Controls (buttons, inputs) are 10, containers 12, sheets 20. */
object BsRadius {
    val xs = 6.dp
    val sm = 8.dp
    val control = 10.dp
    val card = 12.dp
    val sheet = 20.dp
}

object BsSize {
    val controlHeight = 48.dp
    val controlHeightSmall = 36.dp
    val iconBadge = 36.dp
    val icon = 20.dp
    val iconSmall = 16.dp
    val minTouch = 48.dp
}

val BsShapes = Shapes(
    extraSmall = RoundedCornerShape(BsRadius.xs),
    small = RoundedCornerShape(BsRadius.sm),
    medium = RoundedCornerShape(BsRadius.card),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(BsRadius.sheet)
)
