package khatavaani.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LightColorScheme = lightColorScheme(
  primary = LightPrimary,
  onPrimary = LightPrimaryForeground,
  primaryContainer = LightAccent,
  onPrimaryContainer = LightAccentForeground,
  secondary = LightSecondary,
  onSecondary = LightSecondaryForeground,
  secondaryContainer = LightMuted,
  onSecondaryContainer = LightMutedForeground,
  tertiary = LightWarning,
  onTertiary = LightWarningForeground,
  background = LightBackground,
  onBackground = LightForeground,
  surface = LightCard,
  onSurface = LightCardForeground,
  surfaceVariant = LightMuted,
  onSurfaceVariant = LightMutedForeground,
  surfaceContainerLowest = LightCard,
  surfaceContainerLow = LightBackground,
  surfaceContainer = LightSecondary,
  surfaceContainerHigh = LightMuted,
  surfaceContainerHighest = LightAccent,
  outline = LightBorder,
  outlineVariant = LightInputBorder,
  error = LightDestructive,
  onError = LightDestructiveForeground,
)

private val DarkColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = DarkPrimaryForeground,
  primaryContainer = DarkAccent,
  onPrimaryContainer = DarkAccentForeground,
  secondary = DarkSecondary,
  onSecondary = DarkSecondaryForeground,
  secondaryContainer = DarkMuted,
  onSecondaryContainer = DarkMutedForeground,
  tertiary = DarkWarning,
  onTertiary = DarkWarningForeground,
  background = DarkBackground,
  onBackground = DarkForeground,
  surface = DarkCard,
  onSurface = DarkCardForeground,
  surfaceVariant = DarkMuted,
  onSurfaceVariant = DarkMutedForeground,
  surfaceContainerLowest = DarkBackground,
  surfaceContainerLow = DarkCard,
  surfaceContainer = DarkPopover,
  surfaceContainerHigh = DarkSecondary,
  surfaceContainerHighest = DarkAccent,
  outline = DarkBorder,
  outlineVariant = DarkInputBorder,
  error = DarkDestructive,
  onError = DarkDestructiveForeground,
)

private val LocalKhataVaaniColors = staticCompositionLocalOf { LightExtendedColors }

object KhataVaaniTheme {
  val colors: KhataVaaniExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalKhataVaaniColors.current
}

@Composable
fun KhataVaaniTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(LocalKhataVaaniColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = KhataVaaniTypography,
      shapes = KhataVaaniShapes,
      content = content,
    )
  }
}
