package com.example.myplantchecker.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal val LightColors = lightColorScheme(
    primary = Color(0xFF285C3D),
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFDCEACD),
    onSecondaryContainer = Color(0xFF173F27),
    background = Color(0xFFF6F7F2),
    onBackground = Color(0xFF21392A),
    surface = Color(0xFFFFFEFA),
    onSurface = Color(0xFF21392A),
    onSurfaceVariant = Color(0xFF526356)
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFA8D4A8),
    onPrimary = Color(0xFF173B22),
    secondaryContainer = Color(0xFF34563B),
    onSecondaryContainer = Color(0xFFDCEACD),
    background = Color(0xFF141F19),
    onBackground = Color(0xFFE3EBDB),
    surface = Color(0xFF1F2C23),
    onSurface = Color(0xFFE3EBDB),
    onSurfaceVariant = Color(0xFFB7C4B2)
)
