package com.vedmak.companion.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Палитра в духе старой карты: пергамент, тёмное дерево, ведьмачье серебро.
private val Parchment = Color(0xFFF0E6D2)
private val ParchmentDark = Color(0xFF262019)
private val Wood = Color(0xFF5D4632)
private val WoodLight = Color(0xFF8A6A4C)
private val Blood = Color(0xFF8C2B2B)
private val Steel = Color(0xFF4E5A66)

private val LightColors = lightColorScheme(
    primary = Wood,
    onPrimary = Color(0xFFFFF6E6),
    primaryContainer = Color(0xFFE2D3BB),
    onPrimaryContainer = Color(0xFF33261A),
    secondary = Steel,
    onSecondary = Color.White,
    error = Blood,
    background = Parchment,
    onBackground = Color(0xFF2C241C),
    surface = Color(0xFFF7EFDF),
    onSurface = Color(0xFF2C241C),
    surfaceVariant = Color(0xFFE8DCC6),
    onSurfaceVariant = Color(0xFF4E4336),
)

private val DarkColors = darkColorScheme(
    primary = WoodLight,
    onPrimary = Color(0xFF1E1610),
    primaryContainer = Color(0xFF4A3826),
    onPrimaryContainer = Color(0xFFEBDCC3),
    secondary = Color(0xFF9AA8B6),
    onSecondary = Color(0xFF1A2027),
    error = Color(0xFFCF6A6A),
    background = ParchmentDark,
    onBackground = Color(0xFFE6DAC4),
    surface = Color(0xFF2F2820),
    onSurface = Color(0xFFE6DAC4),
    surfaceVariant = Color(0xFF3C332A),
    onSurfaceVariant = Color(0xFFC9BCA4),
)

@Composable
fun VedmakTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
