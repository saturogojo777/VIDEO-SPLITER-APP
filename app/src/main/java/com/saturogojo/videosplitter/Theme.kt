package com.saturogojo.videosplitter

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CalmLightColors = lightColorScheme(
    primary = Color(0xFF49647F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2E5FF),
    onPrimaryContainer = Color(0xFF001D34),
    secondary = Color(0xFF56616D),
    secondaryContainer = Color(0xFFD9E3EF),
    background = Color(0xFFF8F9FC),
    surface = Color(0xFFF8F9FC),
    surfaceVariant = Color(0xFFE1E7EF),
    error = Color(0xFFBA1A1A),
)

private val CalmDarkColors = darkColorScheme(
    primary = Color(0xFFA8C9EE),
    onPrimary = Color(0xFF0B3453),
    primaryContainer = Color(0xFF304B66),
    onPrimaryContainer = Color(0xFFD2E5FF),
    secondary = Color(0xFFBEC8D5),
    secondaryContainer = Color(0xFF3D4854),
    background = Color(0xFF101418),
    surface = Color(0xFF101418),
    surfaceVariant = Color(0xFF414850),
    error = Color(0xFFFFB4AB),
)

@Composable
fun VideoSplitterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) CalmDarkColors else CalmLightColors,
        typography = Typography(),
        content = content,
    )
}
