package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.graphics.Color

val CyanAccent = Color(0xFF6366F1) // Indigo 500
val IndigoAccent = Color(0xFF312E81) // Indigo 900
val MagentaAccent = Color(0xFF4F46E5) // Indigo 600
val ObsidianDark = Color(0xFF050505) // Immersive deep black
val SlateFrosted = Color(0xFF111116) // Deep slate surface

private val DarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    secondary = IndigoAccent,
    tertiary = MagentaAccent,
    background = ObsidianDark,
    surface = SlateFrosted,
    onPrimary = Color.Black,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun MyApplicationTheme(
  content: @Composable () -> Unit,
) {
  // Always use dark theme for cinematic premium experience
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
