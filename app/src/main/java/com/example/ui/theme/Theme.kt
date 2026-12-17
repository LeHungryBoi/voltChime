package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalTactileColors = staticCompositionLocalOf { LightTactileColors }

private val VoltChimeLightColorScheme =
  lightColorScheme(
    primary = SignalOrangeBottom,
    onPrimary = InkOnAccent,
    primaryContainer = WarningFill,
    onPrimaryContainer = WarningInk,
    secondary = KeycapLip,
    onSecondary = InkPrimary,
    secondaryContainer = WellFillSoft,
    onSecondaryContainer = InkPrimary,
    tertiary = LedEmerald,
    onTertiary = InkOnAccent,
    background = ChassisTop,
    onBackground = InkPrimary,
    surface = PanelTop,
    onSurface = InkPrimary,
    surfaceVariant = WellFill,
    onSurfaceVariant = InkSecondary,
    outline = PanelBorder,
    outlineVariant = GrooveDark,
    error = DangerBottom,
    onError = InkOnAccent,
  )

private val VoltChimeDarkColorScheme =
  darkColorScheme(
    primary = DarkSignalOrangeTop,
    onPrimary = InkOnAccent,
    primaryContainer = DarkWarningFill,
    onPrimaryContainer = DarkWarningInk,
    secondary = DarkKeycapTop,
    onSecondary = DarkInkPrimary,
    secondaryContainer = DarkWellFillSoft,
    onSecondaryContainer = DarkInkPrimary,
    tertiary = DarkLedEmerald,
    onTertiary = DarkChassisBottom,
    background = DarkChassisTop,
    onBackground = DarkInkPrimary,
    surface = DarkPanelTop,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkWellFill,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkPanelBorder,
    outlineVariant = DarkGrooveDark,
    error = DarkDangerTop,
    onError = InkOnAccent,
  )

val VoltChimeShapes =
  Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
  )

object VoltChimeTheme {
  val tactile: TactileColors
    @Composable @ReadOnlyComposable get() = LocalTactileColors.current
}

/**
 * Supports light brushed warm aluminum and dark anodized graphite hardware palettes.
 * Dynamic wallpaper colors remain disabled so the tactile hardware aesthetic stays consistent.
 */
@Composable
fun VoltChimeTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val tactileColors = if (darkTheme) DarkTactileColors else LightTactileColors
  val colorScheme = if (darkTheme) VoltChimeDarkColorScheme else VoltChimeLightColorScheme

  CompositionLocalProvider(LocalTactileColors provides tactileColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = VoltChimeTypography,
      shapes = VoltChimeShapes,
      content = content,
    )
  }
}
