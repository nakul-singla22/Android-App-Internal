package com.example.ui.theme

import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = ProfessionalPrimary,
    secondary = ProfessionalSecondary,
    tertiary = ProfessionalPrimaryContainer,
    background = Color(0xFF0F1520),       // Deep Dark Navy-Slate Background
    surface = Color(0xFF161F2E),          // Lighter Dark Navy-Slate Surface
    onPrimary = Color.White,
    onSecondary = Color(0xFFEADDFF),
    onTertiary = Color(0xFF001D36),
    onBackground = Color(0xFFE1E8F2),
    onSurface = Color(0xFFE1E8F2),
    surfaceVariant = Color(0xFF222B3A),
    onSurfaceVariant = Color(0xFFC3D2E6),
    outline = Color(0xFF79747E)
)

private val LightColorScheme = lightColorScheme(
    primary = ProfessionalPrimary,
    secondary = ProfessionalSecondary,
    tertiary = ProfessionalSecondaryContainer,
    background = ProfessionalBackground,
    surface = ProfessionalSurface,
    onPrimary = ProfessionalOnPrimary,
    onSecondary = Color.White,
    onTertiary = ProfessionalOnSecondaryContainer,
    onBackground = ProfessionalOnBackground,
    onSurface = ProfessionalOnSurface,
    surfaceVariant = ProfessionalSurfaceVariant,
    onSurfaceVariant = ProfessionalOnSurfaceVariant,
    outline = ProfessionalOutline,
    primaryContainer = ProfessionalPrimaryContainer,
    onPrimaryContainer = ProfessionalOnPrimaryContainer,
    secondaryContainer = ProfessionalSecondaryContainer,
    onSecondaryContainer = ProfessionalOnSecondaryContainer
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Disable dynamic color by default to preserve the exact 'Professional Polish' custom theme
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
