package com.bangxstream.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF0D0F14)
val CardSurface = Color(0xFF161922)
val ElevatedSurface = Color(0xFF1F2433)
val CoralPrimary = Color(0xFFFF6B4A)
val IndigoSecondary = Color(0xFF7B8CFF)
val TextPrimary = Color(0xFFF3F4F6)
val TextSecondary = Color(0xFF9CA3AF)
val BorderSubtle = Color(0xFF262C3D)

private val BangxStreamDarkColors = darkColorScheme(
    primary = CoralPrimary,
    onPrimary = Color.White,
    secondary = IndigoSecondary,
    onSecondary = Color.White,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = Color(0xFFFF5C6C),
    onError = Color.White
)

@Composable
fun BangxStreamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BangxStreamDarkColors,
        content = content
    )
}
