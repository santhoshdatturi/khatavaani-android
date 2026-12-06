package khatavaani.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light palette tokens (converted from kathavaani-frontend OKLCH tokens)
val LightBackground = Color(0xFFF4F8F5)
val LightForeground = Color(0xFF030704)
val LightCard = Color(0xFFFCFEFD)
val LightCardForeground = Color(0xFF030704)
val LightPrimary = Color(0xFF008D35)
val LightPrimaryForeground = Color(0xFFFAFCFB)
val LightSecondary = Color(0xFFE6EEE7)
val LightSecondaryForeground = Color(0xFF081009)
val LightMuted = Color(0xFFE6EDE8)
val LightMutedForeground = Color(0xFF424A43)
val LightAccent = Color(0xFFDDE8DF)
val LightAccentForeground = Color(0xFF030704)
val LightDestructive = Color(0xFFC5000F)
val LightDestructiveForeground = Color(0xFFFCFCFC)
val LightWarning = Color(0xFFB66300)
val LightWarningForeground = Color(0xFF1B0800)
val LightBorder = Color(0xFFC4CDC6)
val LightInputBorder = Color(0xFFBAC4BC)

// Dark palette tokens (converted from kathavaani-frontend OKLCH tokens)
val DarkBackground = Color(0xFF030403)
val DarkForeground = Color(0xFFF4F8F5)
val DarkCard = Color(0xFF0A0F0B)
val DarkCardForeground = Color(0xFFF4F8F5)
val DarkPopover = Color(0xFF0F1410)
val DarkPrimary = Color(0xFF2CBB67)
val DarkPrimaryForeground = Color(0xFF000802)
val DarkSecondary = Color(0xFF161D17)
val DarkSecondaryForeground = Color(0xFFF4F8F5)
val DarkMuted = Color(0xFF171C18)
val DarkMutedForeground = Color(0xFFAAB4AC)
val DarkAccent = Color(0xFF1B241D)
val DarkAccentForeground = Color(0xFFF4F8F5)
val DarkDestructive = Color(0xFFFF5B5B)
val DarkDestructiveForeground = Color(0xFFFCFCFC)
val DarkWarning = Color(0xFFEFA831)
val DarkWarningForeground = Color(0xFF190900)
val DarkBorder = Color(0x2EE7F2EA)
val DarkInputBorder = Color(0x3DE7F2EA)

/**
 * Extended semantic color tokens from kathavaani-frontend that complement Material 3's ColorScheme.
 */
@Immutable
data class KhataVaaniExtendedColors(
  val card: Color,
  val cardForeground: Color,
  val muted: Color,
  val mutedForeground: Color,
  val accent: Color,
  val accentForeground: Color,
  val border: Color,
  val inputBorder: Color,
  val warning: Color,
  val warningForeground: Color,
)

val LightExtendedColors = KhataVaaniExtendedColors(
  card = LightCard,
  cardForeground = LightCardForeground,
  muted = LightMuted,
  mutedForeground = LightMutedForeground,
  accent = LightAccent,
  accentForeground = LightAccentForeground,
  border = LightBorder,
  inputBorder = LightInputBorder,
  warning = LightWarning,
  warningForeground = LightWarningForeground,
)

val DarkExtendedColors = KhataVaaniExtendedColors(
  card = DarkCard,
  cardForeground = DarkCardForeground,
  muted = DarkMuted,
  mutedForeground = DarkMutedForeground,
  accent = DarkAccent,
  accentForeground = DarkAccentForeground,
  border = DarkBorder,
  inputBorder = DarkInputBorder,
  warning = DarkWarning,
  warningForeground = DarkWarningForeground,
)
