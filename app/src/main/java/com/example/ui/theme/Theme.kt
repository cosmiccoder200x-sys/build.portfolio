package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = BentoDarkPurplePrimary,
    secondary = BentoDarkDeepPurple,
    tertiary = BentoDarkLavenderContainer,
    background = BentoDarkBackground,
    surface = BentoDarkSecondaryCard,
    onPrimary = BentoDarkBackground,
    onSecondary = BentoDarkTextLight,
    onTertiary = BentoDarkTextLight,
    onBackground = BentoDarkTextLight,
    onSurface = BentoDarkTextLight,
    surfaceVariant = BentoDarkSecondaryCard,
    onSurfaceVariant = BentoDarkTextLight,
    outline = BentoDarkGrayBorder,
    primaryContainer = BentoDarkLavenderContainer,
    onPrimaryContainer = BentoDarkTextLight
  )

private val LightColorScheme =
  lightColorScheme(
    primary = BentoPurplePrimary,
    secondary = BentoDeepPurple,
    tertiary = BentoLavenderBorder,
    background = BentoBackground,
    surface = BentoSecondaryCard,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = BentoDeepPurple,
    onBackground = BentoTextDark,
    onSurface = BentoTextDark,
    surfaceVariant = BentoRecentVisitsBg,
    onSurfaceVariant = BentoTextDark.copy(alpha = 0.8f),
    outline = BentoGrayBorder,
    primaryContainer = BentoLavenderContainer,
    onPrimaryContainer = BentoDeepPurple
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Set default dynamicColor to false to enforce the beautiful Bento theme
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
