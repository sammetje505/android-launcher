package com.minimalist.launcher.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFEAEAEA),
    primaryContainer = Color(0xFF2A2A2A),
    secondary = Color(0xFF9E9EA8),
    surface = Color(0xFF141414),
    background = Color(0xFF000000),
    onPrimary = Color(0xFF0A0A0A),
    onBackground = Color(0xFFF2F2F2),
    onSurface = Color(0xFFF5F5F5),
    onSurfaceVariant = Color(0xFFA8A8B0),
    outline = Color(0xFF3A3A3A)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1A1A1A),
    primaryContainer = Color(0xFFE0E0E0),
    secondary = Color(0xFF6B7280),
    surface = Color(0xFFEFEFEF),
    background = Color(0xFFFFFFFF),
    onPrimary = Color.White,
    onBackground = Color(0xFF111111),
    onSurface = Color(0xFF111111),
    onSurfaceVariant = Color(0xFF55555C),
    outline = Color(0xFFCCCCCC)
)

@Composable
fun Theme(
    darkTheme: Boolean = true,
    accentColor: Color = Color(0xFFEAEAEA),
    content: @Composable () -> Unit
) {
    val base = if (darkTheme) DarkColorScheme else LightColorScheme
    val onAccent = if (accentColor.luminance() > 0.5f) Color(0xFF0A0A0A) else Color.White
    val colorScheme = base.copy(
        primary = accentColor,
        primaryContainer = accentColor.copy(alpha = 0.18f),
        onPrimary = onAccent
    )
    androidx.compose.material3.MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
