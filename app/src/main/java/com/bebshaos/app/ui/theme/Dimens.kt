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

/** Corner radii. Controls (buttons, inputs) are 14, containers 20, sheets 28. */
object BsRadius {
    val xs = 8.dp
    val sm = 12.dp
    val control = 14.dp
    val card = 20.dp
    val sheet = 28.dp
}

object BsSize {
    val controlHeight = 54.dp
    val controlHeightSmall = 38.dp
    val iconBadge = 40.dp
    val icon = 20.dp
    val iconSmall = 16.dp
    val minTouch = 48.dp
}

val BsShapes = Shapes(
    extraSmall = RoundedCornerShape(BsRadius.control),
    small = RoundedCornerShape(BsRadius.sm),
    medium = RoundedCornerShape(BsRadius.card),
    large = RoundedCornerShape(BsRadius.card),
    extraLarge = RoundedCornerShape(BsRadius.sheet)
)
