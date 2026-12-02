package com.example.automate.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Форми AutoMate.
 *
 * Радіуси більші за дефолтні Material3: картки авто, витрат і нагадувань
 * читаються як окремі фізичні плитки приладової панелі, а не як рядки списку.
 */
val AutoMateShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)
