package com.techvisiondz.notey.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/*
 * Rounded, continuous-feeling corners. Large surfaces (cards, sheets, glass
 * panels) are generous; small controls stay precise enough to tap.
 */
val NoteyShapes = Shapes(
    extraSmall = RoundedCornerShape(9.dp),
    small = RoundedCornerShape(13.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(25.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

/** iOS-style "squircle" used by icon badges and the brand mark. */
val SquircleShape = RoundedCornerShape(percent = 34)
