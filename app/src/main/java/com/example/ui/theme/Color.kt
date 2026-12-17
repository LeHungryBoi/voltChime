package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Core Light Tactile Hardware Palette (Brushed Warm Aluminum & Ceramic)
val ChassisTop = Color(0xFFEBE8E1)
val ChassisBottom = Color(0xFFDAD6CC)

val PanelTop = Color(0xFFF8F6F1)
val PanelBottom = Color(0xFFEEEBE4)
val PanelBorder = Color(0xFFB5B0A3)
val PanelHighlight = Color(0xFFFFFFFF)
val PanelLip = Color(0xFFC5C0B4)
val PanelDropShadow = Color(0x2B1F1D18)

val WellFill = Color(0xFFD6D2C8)
val WellFillSoft = Color(0xFFE0DCD3)
val WellBorder = Color(0xFFA9A497)
val WellInnerShadow = Color(0x291E1C17)
val WellBottomHighlight = Color(0xCCFDFCF9)

// Recessed Sage-Tinted Hardware LCD Readout
val LcdTop = Color(0xFFC9D2C8)
val LcdBottom = Color(0xFFD5DDD4)
val LcdBorder = Color(0xFF939C92)
val LcdInk = Color(0xFF1A221B)
val LcdInkMuted = Color(0xFF475448)

// Embossed Groove Dividers
val GrooveDark = Color(0xFFC1BCB0)
val GrooveLight = Color(0xE6FFFFFF)

// Signal Orange Primary Keycap (Braun / Industrial Accent)
val SignalOrangeTop = Color(0xFFEC5D24)
val SignalOrangeBottom = Color(0xFFD5450E)
val SignalOrangeBorder = Color(0xFF9E3107)
val SignalOrangeLip = Color(0xFF962E06)
val SignalOrangeHighlight = Color(0x66FFFFFF)
val SignalOrangeTint = Color(0x1FDF4D14)

// Brushed Steel Secondary Keycap
val KeycapTop = Color(0xFFFBF9F5)
val KeycapBottom = Color(0xFFE5E1D8)
val KeycapBorder = Color(0xFFA7A295)
val KeycapLip = Color(0xFFB6B1A4)

// Danger / Delete Keycap
val DangerTop = Color(0xFFD6453A)
val DangerBottom = Color(0xFFB93329)
val DangerBorder = Color(0xFF832018)
val DangerLip = Color(0xFF7A1D15)
val DangerInk = Color(0xFF9E2B22)
val DangerTint = Color(0x1AD6453A)

// Warning Box (Xiaomi / Missing TTS)
val WarningFill = Color(0xFFF2E6CE)
val WarningBorder = Color(0xFFC79B4B)
val WarningInk = Color(0xFF5D400A)

// Hardware LEDs
val LedEmerald = Color(0xFF1A9E57)
val LedEmeraldGlow = Color(0x4D1A9E57)
val LedAmber = Color(0xFFD98014)
val LedAmberGlow = Color(0x4DD98014)
val LedOrange = Color(0xFFE04F16)
val LedOrangeGlow = Color(0x4DE04F16)
val LedRed = Color(0xFFD13A2F)
val LedOff = Color(0xFF9E998E)
val LedRing = Color(0xFF6B675E)

// Printed Hardware Ink
val InkPrimary = Color(0xFF1E1D1A)
val InkSecondary = Color(0xFF4F4C44)
val InkMuted = Color(0xFF6F6B61)
val InkOnAccent = Color(0xFFFFFFFF)
val SnackbarSurface = Color(0xFF262420)
val SnackbarBorder = Color(0xFF4A463E)
val SnackbarInk = Color(0xFFF5F3EE)
val ScrimOverlay = Color(0x73191814)

@Immutable
data class TactileColors(
  val chassisTop: Color = ChassisTop,
  val chassisBottom: Color = ChassisBottom,
  val panelTop: Color = PanelTop,
  val panelBottom: Color = PanelBottom,
  val panelBorder: Color = PanelBorder,
  val panelHighlight: Color = PanelHighlight,
  val panelLip: Color = PanelLip,
  val panelDropShadow: Color = PanelDropShadow,
  val wellFill: Color = WellFill,
  val wellFillSoft: Color = WellFillSoft,
  val wellBorder: Color = WellBorder,
  val wellInnerShadow: Color = WellInnerShadow,
  val wellBottomHighlight: Color = WellBottomHighlight,
  val lcdTop: Color = LcdTop,
  val lcdBottom: Color = LcdBottom,
  val lcdBorder: Color = LcdBorder,
  val lcdInk: Color = LcdInk,
  val lcdInkMuted: Color = LcdInkMuted,
  val grooveDark: Color = GrooveDark,
  val grooveLight: Color = GrooveLight,
  val primaryTop: Color = SignalOrangeTop,
  val primaryBottom: Color = SignalOrangeBottom,
  val primaryBorder: Color = SignalOrangeBorder,
  val primaryLip: Color = SignalOrangeLip,
  val primaryHighlight: Color = SignalOrangeHighlight,
  val primaryTint: Color = SignalOrangeTint,
  val keycapTop: Color = KeycapTop,
  val keycapBottom: Color = KeycapBottom,
  val keycapBorder: Color = KeycapBorder,
  val keycapLip: Color = KeycapLip,
  val dangerTop: Color = DangerTop,
  val dangerBottom: Color = DangerBottom,
  val dangerBorder: Color = DangerBorder,
  val dangerLip: Color = DangerLip,
  val dangerInk: Color = DangerInk,
  val dangerTint: Color = DangerTint,
  val warningFill: Color = WarningFill,
  val warningBorder: Color = WarningBorder,
  val warningInk: Color = WarningInk,
  val ledEmerald: Color = LedEmerald,
  val ledEmeraldGlow: Color = LedEmeraldGlow,
  val ledAmber: Color = LedAmber,
  val ledAmberGlow: Color = LedAmberGlow,
  val ledOrange: Color = LedOrange,
  val ledOrangeGlow: Color = LedOrangeGlow,
  val ledRed: Color = LedRed,
  val ledOff: Color = LedOff,
  val ledRing: Color = LedRing,
  val inkPrimary: Color = InkPrimary,
  val inkSecondary: Color = InkSecondary,
  val inkMuted: Color = InkMuted,
  val inkOnAccent: Color = InkOnAccent,
  val snackbarSurface: Color = SnackbarSurface,
  val snackbarBorder: Color = SnackbarBorder,
  val snackbarInk: Color = SnackbarInk,
  val scrim: Color = ScrimOverlay,
)
