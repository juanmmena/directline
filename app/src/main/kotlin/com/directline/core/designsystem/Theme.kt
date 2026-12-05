package com.directline.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.directline.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
  primary = Color(0xFF00685D),
  onPrimary = Color(0xFFFFFFFF),
  primaryContainer = Color(0xFF008376),
  onPrimaryContainer = Color(0xFFF4FFFB),
  secondary = Color(0xFF006D2F),
  onSecondary = Color(0xFFFFFFFF),
  secondaryContainer = Color(0xFFC5F2E8),
  onSecondaryContainer = Color(0xFF00382F),
  tertiary = Color(0xFF006860),
  onTertiary = Color(0xFFFFFFFF),
  tertiaryContainer = Color(0xFF248279),
  onTertiaryContainer = Color(0xFFF3FFFC),
  error = Color(0xFFBA1A1A),
  onError = Color(0xFFFFFFFF),
  errorContainer = Color(0xFFFFDAD6),
  onErrorContainer = Color(0xFF93000A),
  background = Color(0xFFFAF8FF),
  onBackground = Color(0xFF131B2E),
  surface = Color(0xFFFAF8FF),
  onSurface = Color(0xFF131B2E),
  surfaceVariant = Color(0xFFDAE2FD),
  onSurfaceVariant = Color(0xFF3D4946),
  outline = Color(0xFF6D7A77),
  outlineVariant = Color(0xFFBDC9C5),
  scrim = Color(0xFF000000),
  inverseSurface = Color(0xFF283044),
  inverseOnSurface = Color(0xFFEEF0FF),
  inversePrimary = Color(0xFF72D8C8),
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFF2F3FF),
  surfaceContainer = Color(0xFFEAEDFF),
  surfaceContainerHigh = Color(0xFFE2E7FF),
  surfaceContainerHighest = Color(0xFFDAE2FD),
)

private val DarkColorScheme = darkColorScheme(
  primary = Color(0xFF72D8C8),
  onPrimary = Color(0xFF003731),
  primaryContainer = Color(0xFF005047),
  onPrimaryContainer = Color(0xFF8FF4E3),
  secondary = Color(0xFF3DE273),
  onSecondary = Color(0xFF003915),
  secondaryContainer = Color(0xFF005047),
  onSecondaryContainer = Color(0xFF8FF4E3),
  tertiary = Color(0xFF80D5CB),
  onTertiary = Color(0xFF003733),
  tertiaryContainer = Color(0xFF00504A),
  onTertiaryContainer = Color(0xFF9CF2E8),
  error = Color(0xFFFFB4AB),
  onError = Color(0xFF690005),
  errorContainer = Color(0xFF93000A),
  onErrorContainer = Color(0xFFFFDAD6),
  background = Color(0xFF0F172A),
  onBackground = Color(0xFFEEF0FF),
  surface = Color(0xFF0F172A),
  onSurface = Color(0xFFEEF0FF),
  surfaceVariant = Color(0xFF283044),
  onSurfaceVariant = Color(0xFFBEC6E0),
  outline = Color(0xFF8990A8),
  outlineVariant = Color(0xFF3F465C),
  scrim = Color(0xFF000000),
  inverseSurface = Color(0xFFEEF0FF),
  inverseOnSurface = Color(0xFF131B2E),
  inversePrimary = Color(0xFF00685D),
  surfaceContainerLowest = Color(0xFF131B2E),
  surfaceContainerLow = Color(0xFF182238),
  surfaceContainer = Color(0xFF1E2942),
  surfaceContainerHigh = Color(0xFF263350),
  surfaceContainerHighest = Color(0xFF303E5E),
)

@Immutable
data class DirectlineExtendedColors(
  val primaryFixed: Color,
  val onPrimaryFixedVariant: Color,
  val tertiaryFixed: Color,
  val onTertiaryFixedVariant: Color,
)

private val LightExtendedColors = DirectlineExtendedColors(
  primaryFixed = Color(0xFF8FF4E3),
  onPrimaryFixedVariant = Color(0xFF005047),
  tertiaryFixed = Color(0xFF9CF2E8),
  onTertiaryFixedVariant = Color(0xFF00504A),
)

private val DarkExtendedColors = DirectlineExtendedColors(
  primaryFixed = Color(0xFF005047),
  onPrimaryFixedVariant = Color(0xFF8FF4E3),
  tertiaryFixed = Color(0xFF00504A),
  onTertiaryFixedVariant = Color(0xFF9CF2E8),
)

val LocalDirectlineColors = staticCompositionLocalOf { LightExtendedColors }

val DirectlineTypography = Typography(
  headlineMedium = TextStyle(
    fontWeight = FontWeight.SemiBold,
    fontSize = 22.sp,
    lineHeight = 28.sp,
  ),
  headlineSmall = TextStyle(
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 26.sp,
  ),
  titleLarge = TextStyle(
    fontWeight = FontWeight.SemiBold,
    fontSize = 19.sp,
    lineHeight = 24.sp,
  ),
  titleMedium = TextStyle(
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
  ),
  titleSmall = TextStyle(
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
  ),
  bodyLarge = TextStyle(
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 24.sp,
  ),
  bodyMedium = TextStyle(
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp,
  ),
  bodySmall = TextStyle(
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
  ),
  labelLarge = TextStyle(
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 20.sp,
  ),
  labelMedium = TextStyle(
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
  ),
  labelSmall = TextStyle(
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 14.sp,
  ),
)

object DirectlineMonoText {
  val labelCode = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.25.sp,
  )
  val labelCodeSm = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.4.sp,
  )
}

object DirectlineSpacing {
  val xs = 4.dp
  val sm = 8.dp
  val md = 16.dp
  val lg = 24.dp
  val xl = 32.dp
  val maxReadableWidth = 680.dp
}

@Composable
fun resolveDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
  ThemeMode.SYSTEM -> isSystemInDarkTheme()
  ThemeMode.LIGHT -> false
  ThemeMode.DARK -> true
}

@Composable
fun DirectlineTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val darkTheme = resolveDarkTheme(themeMode)
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(LocalDirectlineColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = DirectlineTypography,
      content = content,
    )
  }
}
