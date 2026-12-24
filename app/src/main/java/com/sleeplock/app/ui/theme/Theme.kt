package com.sleeplock.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF5C044),
    onPrimary = Color(0xFF1A1B2E),
    secondary = Color(0xFF7C83FF),
    background = Color(0xFF0F1017),
    surface = Color(0xFF1A1B2E),
    surfaceVariant = Color(0xFF23243A),
    onBackground = Color(0xFFECEAF3),
    onSurface = Color(0xFFECEAF3),
    error = Color(0xFFE53935),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF8A6D00),
    background = Color(0xFFFAF8F2),
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1A1B2E),
    onSurface = Color(0xFF1A1B2E),
)

@Composable
fun SleepLockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}