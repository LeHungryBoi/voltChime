package com.example.ui.bench

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * VC-800 Bench Console palette. Dark = anodized gunmetal, Light = bead-blasted warm aluminum.
 * Mirrors the tokens of demo/v1-bench-console/css/tokens.css so the optional skin matches the
 * concept demo, including the smoked-glass amber VFD and cream analog meter paper.
 */
@Immutable
data class BenchColors(
  val isDark: Boolean,
  val backdropTop: Color,
  val backdropBottom: Color,
  val chassisHi: Color,
  val chassisMid: Color,
  val chassisLo: Color,
  val plateHi: Color,
  val plateMid: Color,
  val plateLo: Color,
  val plateBorder: Color,
  val plateTopHi: Color,
  val plateBevelLo: Color,
  val wellBg: Color,
  val wellHi: Color,
  val wellLo: Color,
  val wellLip: Color,
  val silk: Color,
  val silkStrong: Color,
  val silkMuted: Color,
  val silkDim: Color,
  val keyTop: Color,
  val keyMid: Color,
  val keyBot: Color,
  val keySkirt: Color,
  val keyBorder: Color,
  val keyText: Color,
  val accent: Color,
  val accentHi: Color,
  val accentLo: Color,
  val accentSkirt: Color,
  val accentBorder: Color,
  val ledEmerald: Color,
  val ledAmber: Color,
  val ledOrange: Color,
  val ledRed: Color,
  val ledOff: Color,
  val grooveDark: Color,
  val grooveLight: Color,
  val scrim: Color,
)

val DarkBenchColors =
  BenchColors(
    isDark = true,
    backdropTop = Color(0xFF1C1E1C),
    backdropBottom = Color(0xFF0B0C0B),
    chassisHi = Color(0xFF3B3C3A),
    chassisMid = Color(0xFF2B2C2A),
    chassisLo = Color(0xFF1D1E1C),
    plateHi = Color(0xFF353633),
    plateMid = Color(0xFF2D2E2B),
    plateLo = Color(0xFF252623),
    plateBorder = Color(0xFF141513),
    plateTopHi = Color(0x1FFFFFFF),
    plateBevelLo = Color(0xBF000000),
    wellBg = Color(0xFF161715),
    wellHi = Color(0xFF1C1D1A),
    wellLo = Color(0xFF10110F),
    wellLip = Color(0x17FFFFFF),
    silk = Color(0xFFD8D4C8),
    silkStrong = Color(0xFFF0EDE4),
    silkMuted = Color(0xFF97948A),
    silkDim = Color(0xFF6E6C64),
    keyTop = Color(0xFF3D3E3A),
    keyMid = Color(0xFF32332F),
    keyBot = Color(0xFF292A27),
    keySkirt = Color(0xFF121311),
    keyBorder = Color(0xFF171815),
    keyText = Color(0xFFECE9DF),
    accent = Color(0xFFEC5D24),
    accentHi = Color(0xFFF77A40),
    accentLo = Color(0xFFC9410C),
    accentSkirt = Color(0xFF7C2503),
    accentBorder = Color(0xFF5E1B02),
    ledEmerald = Color(0xFF2ED47A),
    ledAmber = Color(0xFFF5A623),
    ledOrange = Color(0xFFFF6A2B),
    ledRed = Color(0xFFFF4D3D),
    ledOff = Color(0xFF262722),
    grooveDark = Color(0xA6000000),
    grooveLight = Color(0x17FFFFFF),
    scrim = Color(0xB3000000),
  )

val LightBenchColors =
  BenchColors(
    isDark = false,
    backdropTop = Color(0xFFB9B3A6),
    backdropBottom = Color(0xFF6C675D),
    chassisHi = Color(0xFFF0EDE5),
    chassisMid = Color(0xFFE2DED4),
    chassisLo = Color(0xFFCFCABE),
    plateHi = Color(0xFFF8F6F0),
    plateMid = Color(0xFFEFECE4),
    plateLo = Color(0xFFE2DED4),
    plateBorder = Color(0xFFA8A294),
    plateTopHi = Color(0xD9FFFFFF),
    plateBevelLo = Color(0x52504A3C),
    wellBg = Color(0xFFCBC6BA),
    wellHi = Color(0xFFC2BDB1),
    wellLo = Color(0xFFD8D4C9),
    wellLip = Color(0xD9FFFFFF),
    silk = Color(0xFF2B2A26),
    silkStrong = Color(0xFF1B1A17),
    silkMuted = Color(0xFF5E5B52),
    silkDim = Color(0xFF7C786D),
    keyTop = Color(0xFFF7F5EF),
    keyMid = Color(0xFFEBE7DE),
    keyBot = Color(0xFFD9D4C8),
    keySkirt = Color(0xFFA39D90),
    keyBorder = Color(0xFFB0AA9C),
    keyText = Color(0xFF22211D),
    accent = Color(0xFFEC5D24),
    accentHi = Color(0xFFF77A40),
    accentLo = Color(0xFFC9410C),
    accentSkirt = Color(0xFF7C2503),
    accentBorder = Color(0xFF5E1B02),
    ledEmerald = Color(0xFF2ED47A),
    ledAmber = Color(0xFFF5A623),
    ledOrange = Color(0xFFFF6A2B),
    ledRed = Color(0xFFFF4D3D),
    ledOff = Color(0xFF8F8A7F),
    grooveDark = Color(0x73787264),
    grooveLight = Color(0xE6FFFFFF),
    scrim = Color(0x8C191814),
  )

val LocalBenchColors = staticCompositionLocalOf { DarkBenchColors }

object BenchTheme {
  val colors: BenchColors
    @Composable @ReadOnlyComposable get() = LocalBenchColors.current
}
