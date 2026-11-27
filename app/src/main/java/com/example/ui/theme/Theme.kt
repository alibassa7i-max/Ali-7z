package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class EchoExtendedColors(
  val incomingBubble: Color,
  val onIncomingBubble: Color,
  val outgoingBubble: Color,
  val onOutgoingBubble: Color,
  val unreadBadge: Color,
  val onUnreadBadge: Color,
  val warningBannerBg: Color,
  val warningBannerFg: Color,
)

val LocalEchoColors = staticCompositionLocalOf {
  EchoExtendedColors(
    incomingBubble = LightSurfaceVariant,
    onIncomingBubble = LightOnSurface,
    outgoingBubble = LightPrimary,
    onOutgoingBubble = LightOnPrimary,
    unreadBadge = LightTertiary,
    onUnreadBadge = LightOnTertiary,
    warningBannerBg = Color(0xFFFEF3C7),
    warningBannerFg = Color(0xFF92400E),
  )
}

private val LightColorScheme = lightColorScheme(
  primary = LightPrimary,
  onPrimary = LightOnPrimary,
  primaryContainer = LightPrimaryContainer,
  onPrimaryContainer = LightOnPrimaryContainer,
  secondary = LightSecondary,
  onSecondary = LightOnSecondary,
  secondaryContainer = LightSecondaryContainer,
  onSecondaryContainer = LightOnSecondaryContainer,
  tertiary = LightTertiary,
  onTertiary = LightOnTertiary,
  tertiaryContainer = LightTertiaryContainer,
  onTertiaryContainer = LightOnTertiaryContainer,
  background = LightBackground,
  onBackground = LightOnBackground,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  outline = LightOutline,
  outlineVariant = LightOutlineVariant,
  error = LightError,
  onError = LightOnError,
  errorContainer = LightErrorContainer,
  onErrorContainer = LightOnErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = DarkOnPrimary,
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = DarkOnPrimaryContainer,
  secondary = DarkSecondary,
  onSecondary = DarkOnSecondary,
  secondaryContainer = DarkSecondaryContainer,
  onSecondaryContainer = DarkOnSecondaryContainer,
  tertiary = DarkTertiary,
  onTertiary = DarkOnTertiary,
  tertiaryContainer = DarkTertiaryContainer,
  onTertiaryContainer = DarkOnTertiaryContainer,
  background = DarkBackground,
  onBackground = DarkOnBackground,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = DarkOutline,
  outlineVariant = DarkOutlineVariant,
  error = DarkError,
  onError = DarkOnError,
  errorContainer = DarkErrorContainer,
  onErrorContainer = DarkOnErrorContainer,
)

private val EchoShapes = Shapes(
  small = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
  medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
  large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
)

@Composable
fun EchoSmsTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors =
    if (darkTheme) {
      EchoExtendedColors(
        incomingBubble = DarkSurfaceVariant,
        onIncomingBubble = DarkOnSurface,
        outgoingBubble = DarkPrimary,
        onOutgoingBubble = DarkOnPrimary,
        unreadBadge = DarkTertiary,
        onUnreadBadge = DarkOnTertiary,
        warningBannerBg = Color(0xFF451A03),
        warningBannerFg = Color(0xFFFDE68A),
      )
    } else {
      EchoExtendedColors(
        incomingBubble = LightSurfaceVariant,
        onIncomingBubble = LightOnSurface,
        outgoingBubble = LightPrimary,
        onOutgoingBubble = LightOnPrimary,
        unreadBadge = LightTertiary,
        onUnreadBadge = LightOnTertiary,
        warningBannerBg = Color(0xFFFEF3C7),
        warningBannerFg = Color(0xFF92400E),
      )
    }

  CompositionLocalProvider(LocalEchoColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = EchoTypography,
      shapes = EchoShapes,
      content = content,
    )
  }
}
