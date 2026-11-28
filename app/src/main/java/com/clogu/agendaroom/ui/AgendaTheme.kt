package com.clogu.agendaroom.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val lightColors = lightColorScheme(
    primary = Color(0xFF176557),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCBEDE1),
    onPrimaryContainer = Color(0xFF123A32),
    secondary = Color(0xFF48645C),
    secondaryContainer = Color(0xFFDFEBE4),
    onSecondaryContainer = Color(0xFF233D36),
    background = Color(0xFFF5F8F4),
    surface = Color(0xFFF5F8F4),
    surfaceContainerLowest = Color.White,
    onSurface = Color(0xFF192622),
    onSurfaceVariant = Color(0xFF42564E),
    outlineVariant = Color(0xFFC6D4CB),
)

private val darkColors = darkColorScheme(
    primary = Color(0xFF9DD9C6),
    onPrimary = Color(0xFF07392D),
    primaryContainer = Color(0xFF174E41),
    onPrimaryContainer = Color(0xFFCBEDE1),
    secondary = Color(0xFFB1CCC1),
    secondaryContainer = Color(0xFF2C453D),
    onSecondaryContainer = Color(0xFFDAE9E1),
    background = Color(0xFF131D1A),
    surface = Color(0xFF131D1A),
    surfaceContainerLowest = Color(0xFF192622),
    onSurface = Color(0xFFE0ECE5),
    onSurfaceVariant = Color(0xFFB5C9BF),
    outlineVariant = Color(0xFF42564E),
)

@Composable
fun AgendaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColors else lightColors,
        content = content,
    )
}
