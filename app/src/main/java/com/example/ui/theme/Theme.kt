package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.model.AppThemeMode

private val DarkColors = darkColorScheme(
  primary = IndigoAccent,
  onPrimary = Color.White,
  primaryContainer = IndigoContainerDark,
  onPrimaryContainer = IndigoAccentSoft,
  secondary = StatusEmerald,
  onSecondary = Color.Black,
  secondaryContainer = StatusEmeraldContainerDark,
  onSecondaryContainer = StatusEmerald,
  tertiary = StatusAmber,
  tertiaryContainer = StatusAmberContainerDark,
  onTertiaryContainer = StatusAmber,
  background = ObsidianBackground,
  onBackground = ObsidianTextPrimary,
  surface = ObsidianSurface,
  onSurface = ObsidianTextPrimary,
  surfaceVariant = ObsidianSurfaceHigh,
  onSurfaceVariant = ObsidianTextSecondary,
  outline = ObsidianOutline,
  outlineVariant = ObsidianOutline,
  error = StatusRose,
)

private val LightColors = lightColorScheme(
  primary = IndigoAccent,
  onPrimary = Color.White,
  primaryContainer = IndigoContainerLight,
  onPrimaryContainer = IndigoAccent,
  secondary = StatusEmerald,
  onSecondary = Color.White,
  secondaryContainer = StatusEmeraldContainerLight,
  onSecondaryContainer = Color(0xFF0E7A43),
  tertiary = StatusAmber,
  tertiaryContainer = StatusAmberContainerLight,
  onTertiaryContainer = Color(0xFF8C5800),
  background = DaylightBackground,
  onBackground = DaylightTextPrimary,
  surface = DaylightSurface,
  onSurface = DaylightTextPrimary,
  surfaceVariant = DaylightSurfaceHigh,
  onSurfaceVariant = DaylightTextSecondary,
  outline = DaylightOutline,
  outlineVariant = DaylightOutline,
  error = StatusRose,
)

val DynamicMotionShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(26.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun DynamicMotionTheme(
  themeMode: AppThemeMode = AppThemeMode.DARK,
  content: @Composable () -> Unit,
) {
  val useDark =
    when (themeMode) {
      AppThemeMode.SYSTEM -> isSystemInDarkTheme()
      AppThemeMode.LIGHT -> false
      AppThemeMode.DARK -> true
    }

  MaterialTheme(
    colorScheme = if (useDark) DarkColors else LightColors,
    typography = DynamicMotionTypography,
    shapes = DynamicMotionShapes,
    content = content,
  )
}
