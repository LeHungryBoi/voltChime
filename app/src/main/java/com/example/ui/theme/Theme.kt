package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalTactileColors = staticCompositionLocalOf { TactileColors() }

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
 * Intentionally disables Android dynamic wallpaper colors so the tactile brushed-aluminum
 * and signal-orange hardware identity stays crisp and consistent.
 */
@Composable
fun VoltChimeTheme(
  tactileColors: TactileColors = TactileColors(),
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalTactileColors provides tactileColors) {
    MaterialTheme(
      colorScheme = VoltChimeLightColorScheme,
      typography = VoltChimeTypography,
      shapes = VoltChimeShapes,
      content = content,
    )
  }
}
