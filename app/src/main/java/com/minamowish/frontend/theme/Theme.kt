package com.minamowish.frontend.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
  primary = MintPrimary,
  onPrimary = Color.White,
  primaryContainer = MintSoftContainer,
  onPrimaryContainer = DeepInk,
  secondary = WaterSecondary,
  onSecondary = Color.White,
  secondaryContainer = WaterContainer,
  onSecondaryContainer = DeepInk,
  tertiary = WarmAmber,
  onTertiary = Color.White,
  tertiaryContainer = WarmAmberContainer,
  onTertiaryContainer = DeepInk,
  error = DiscardRed,
  onError = Color.White,
  errorContainer = DiscardRedContainer,
  onErrorContainer = DiscardRed,
  background = PaperBackground,
  onBackground = DeepInk,
  surface = SurfaceWhite,
  onSurface = DeepInk,
  surfaceVariant = SurfaceSoft,
  onSurfaceVariant = MutedInk,
  outline = SubtleOutline,
  outlineVariant = MintBorder,
)

private val DarkColors = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = DarkOnPrimary,
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = DarkOnBackground,
  secondary = Color(0xFF8CC5D4),
  onSecondary = Color(0xFF0A323D),
  secondaryContainer = Color(0xFF1A434F),
  onSecondaryContainer = DarkOnBackground,
  tertiary = Color(0xFFE5C46D),
  onTertiary = Color(0xFF3E2E00),
  tertiaryContainer = Color(0xFF53400B),
  onTertiaryContainer = DarkOnBackground,
  error = Color(0xFFF2968E),
  onError = Color(0xFF4E1510),
  errorContainer = Color(0xFF6A231E),
  onErrorContainer = DarkOnBackground,
  background = DarkBackground,
  onBackground = DarkOnBackground,
  surface = DarkSurface,
  onSurface = DarkOnBackground,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = DarkOutline,
  outlineVariant = Color(0xFF284237),
)

private val MinamoShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MinamoTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colors = if (darkTheme) DarkColors else LightColors
  MaterialTheme(
    colorScheme = colors,
    typography = MinamoTypography,
    shapes = MinamoShapes,
    content = content,
  )
}
