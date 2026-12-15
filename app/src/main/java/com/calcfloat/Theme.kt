package com.calcfloat

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD9A441),
    onPrimary = Color(0xFF1B242B),
    primaryContainer = Color(0xFF23303D),
    onPrimaryContainer = Color(0xFFF7F6F1),
    secondary = Color(0xFF4F6B7A),
    onSecondary = Color(0xFFF7F6F1),
    background = Color(0xFF141B22),
    onBackground = Color(0xFFF4F6FA),
    surface = Color(0xFF1C2630),
    onSurface = Color(0xFFF4F6FA),
    onSurfaceVariant = Color(0xFFB7C2CC),
    outline = Color(0xFF4F6B7A)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF23303D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E2EC),
    onPrimaryContainer = Color(0xFF1B242B),
    secondary = Color(0xFFD9A441),
    onSecondary = Color(0xFF1B242B),
    background = Color(0xFFF4F6F8),
    onBackground = Color(0xFF181C22),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181C22),
    onSurfaceVariant = Color(0xFF52606D),
    outline = Color(0xFF9FB3C8)
)

@Composable
fun CalcFloatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}
