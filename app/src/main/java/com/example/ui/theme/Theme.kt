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

private val DarkColorScheme =
  darkColorScheme(
    primary = Gold80,
    secondary = Amber80,
    tertiary = Mystic80,
    background = MedievalDarkBg,
    surface = MedievalSurface,
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = MedievalText,
    onSurface = MedievalText
  )

private val LightColorScheme =
  lightColorScheme(
    primary = Gold40,
    secondary = Crimson40,
    tertiary = StoneGray40,
    background = Color(0xFFFAF9F6), // Alabaster/Ivory
    surface = Color(0xFFF0EAD6),    // Eggshell
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF2C2C2C),
    onSurface = Color(0xFF2C2C2C)
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
