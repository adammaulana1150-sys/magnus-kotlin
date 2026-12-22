package com.magnuskotlin.chess.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = ForestGreen,
    onPrimary = WarmIvory,
    primaryContainer = Color(0xFFDCE9DF),
    onPrimaryContainer = Color(0xFF1D382B),
    secondary = Color(0xFF80664A),
    background = WarmIvory,
    onBackground = Color(0xFF202923),
    surface = Color(0xFFFFFEFA),
    onSurface = Color(0xFF202923),
    surfaceVariant = BoardLight,
    onSurfaceVariant = Color(0xFF59645C)
)

private val DarkColors = darkColorScheme(
    primary = LightForestGreen,
    onPrimary = Color(0xFF183528),
    primaryContainer = Color(0xFF2C4939),
    onPrimaryContainer = Color(0xFFD7E9DC),
    secondary = Color(0xFFD2B795),
    background = DarkForest,
    onBackground = Color(0xFFE5EAE5),
    surface = Color(0xFF202C24),
    onSurface = Color(0xFFE5EAE5),
    surfaceVariant = Color(0xFFDED4BF),
    onSurfaceVariant = Color(0xFFB9C4BB)
)

@Composable
fun MagnusKotlinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MagnusTypography,
        content = content
    )
}
