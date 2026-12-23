package com.gymlog2.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0E7C66),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF356B54),
    tertiary = Color(0xFFD97A2B),
    background = Color(0xFFF6F7F5),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE8EDEA)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF5EC9B0),
    secondary = Color(0xFF9CC8B2),
    tertiary = Color(0xFFFFB26B),
    background = Color(0xFF0F1412),
    surface = Color(0xFF171D1A),
    surfaceVariant = Color(0xFF222B26)
)

@Composable
fun GymLogTheme(content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = scheme, content = content)
}
