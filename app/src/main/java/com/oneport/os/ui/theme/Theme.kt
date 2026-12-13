package com.oneport.os.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF09090B)
val SurfaceGlass = Color(0xFF18181B)
val CrimsonAccent = Color(0xFFDC2626)
val MintAccent = Color(0xFF10B981)
val AmberWarn = Color(0xFFF59E0B)
val PurpleExp = Color(0xFFD946EF)

private val OnePortColors = darkColorScheme(
    primary = CrimsonAccent,
    secondary = MintAccent,
    background = ObsidianBg,
    surface = SurfaceGlass,
    onPrimary = Color.White,
    onBackground = Color(0xFFF4F4F5),
    onSurface = Color(0xFFF4F4F5)
)

@Composable
fun OnePortTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OnePortColors,
        content = content
    )
}
