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
    primary = DarkPolishPrimary,
    secondary = DarkPolishSecondary,
    tertiary = DarkPolishTextMuted,
    background = DarkPolishBg,
    surface = DarkPolishSurface,
    onPrimary = Color(0xFF0F3900),
    onSecondary = DarkPolishTextLight,
    onBackground = DarkPolishTextLight,
    onSurface = DarkPolishTextLight,
    error = DarkPolishError
  )

private val LightColorScheme =
  lightColorScheme(
    primary = PolishPrimary,
    secondary = PolishSecondary,
    tertiary = PolishTextMuted,
    background = PolishBackground,
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = PolishTextDark,
    onBackground = PolishTextDark,
    onSurface = PolishTextDark,
    error = PolishError
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Disable dynamic color by default to enforce branding Emerald green scheme
  dynamicColor: Boolean = false,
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
