package com.magnuskotlin.chess.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val MagnusTypography = Typography().let { defaults ->
    defaults.copy(
        headlineMedium = defaults.headlineMedium.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.4).sp
        ),
        titleMedium = defaults.titleMedium.copy(fontWeight = FontWeight.Medium)
    )
}
