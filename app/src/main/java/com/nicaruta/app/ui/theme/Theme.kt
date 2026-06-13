package com.nicaruta.app.ui.theme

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
    primary = DarkNicaNavyPrimary,
    secondary = DarkNicaNavySecondary,
    tertiary = DarkNicaGoldAccent,
    background = DarkNicaNavyBg,
    surface = DarkNicaNavyCard,
    onPrimary = Color(0xFF0F172A),
    onSecondary = DarkBlueTextVal,
    onBackground = DarkLightText,
    onSurface = DarkDarkText,
    surfaceVariant = DarkSurfaceVariant
  )

private val LightColorScheme =
  lightColorScheme(
    primary = LightNicaNavyPrimary,
    secondary = LightNicaNavySecondary,
    tertiary = LightNicaGoldAccent,
    background = LightNicaNavyBg,
    surface = LightNicaNavyCard,
    onPrimary = Color.White,
    onSecondary = LightDarkBlueText,
    onBackground = LightLightText,
    onSurface = LightDarkText,
    surfaceVariant = LightSurfaceVariant
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is disabled by default to preserve custom brand colors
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

  // Bind dynamic global styles so legacy layout files reflect changes smoothly
  NicaNavyPrimary = colorScheme.primary
  NicaNavySecondary = colorScheme.secondary
  NicaNavyCard = colorScheme.surface
  NicaNavyBg = colorScheme.background
  NicaGoldAccent = colorScheme.tertiary
  TechGreen = if (darkTheme) DarkTechGreen else LightTechGreen
  LightText = colorScheme.onBackground
  DarkText = colorScheme.onSurface
  BorderColor = if (darkTheme) DarkBorderColor else LightBorderColor
  MutedText = if (darkTheme) DarkMutedText else LightMutedText
  SurfaceVariant = colorScheme.surfaceVariant
  DarkBlueText = colorScheme.onSecondary

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
