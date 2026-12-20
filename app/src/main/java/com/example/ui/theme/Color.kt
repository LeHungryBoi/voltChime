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

// Alternating take-editor level bands (odd/even boxes)
val LevelBandDarkTop = Color(0xFFC6C2B6)
val LevelBandDarkBottom = Color(0xFFBBB7AA)
val LevelBandLightTop = Color(0xFFE6E2D9)
val LevelBandLightBottom = Color(0xFFDCD8CE)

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

// Per-take signal colors (indexed by take order)
val TakeColors =
  listOf(
    Color(0xFFFF6A2B),
    Color(0xFFFFC43D),
    Color(0xFF2ED47A),
    Color(0xFF39C6E0),
    Color(0xFF5B8CFF),
    Color(0xFFB07CFF),
    Color(0xFFFF6FAE),
    Color(0xFFFF5C52),
    Color(0xFFB8E335),
  )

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

// Dark Anodized Aluminum & Matte Graphite Hardware Palette
val DarkChassisTop = Color(0xFF1F1F1C)
val DarkChassisBottom = Color(0xFF141412)

val DarkPanelTop = Color(0xFF2B2B27)
val DarkPanelBottom = Color(0xFF22221F)
val DarkPanelBorder = Color(0xFF42413B)
val DarkPanelHighlight = Color(0x2BFFFFFF)
val DarkPanelLip = Color(0xFF121210)
val DarkPanelDropShadow = Color(0x88000000)

val DarkWellFill = Color(0xFF171714)
val DarkWellFillSoft = Color(0xFF1C1C19)
val DarkWellBorder = Color(0xFF35342F)
val DarkWellInnerShadow = Color(0x73000000)
val DarkWellBottomHighlight = Color(0x24FFFFFF)

// Backlit Dark Charcoal-Sage Hardware LCD Readout
val DarkLcdTop = Color(0xFF151E17)
val DarkLcdBottom = Color(0xFF1B271E)
val DarkLcdBorder = Color(0xFF344738)
val DarkLcdInk = Color(0xFFDDEEE0)
val DarkLcdInkMuted = Color(0xFF8CA891)

// Dark alternating take-editor level bands (odd/even boxes)
val DarkLevelBandDarkTop = Color(0xFF131312)
val DarkLevelBandDarkBottom = Color(0xFF0F0F0E)
val DarkLevelBandLightTop = Color(0xFF272723)
val DarkLevelBandLightBottom = Color(0xFF20201D)

// Dark Embossed Groove Dividers
val DarkGrooveDark = Color(0xFF11110F)
val DarkGrooveLight = Color(0x1EFFFFFF)

// Dark Signal Orange Primary Keycap (high contrast)
val DarkSignalOrangeTop = Color(0xFFF26830)
val DarkSignalOrangeBottom = Color(0xFFD94A12)
val DarkSignalOrangeBorder = Color(0xFFFF8C5E)
val DarkSignalOrangeLip = Color(0xFF7B2504)
val DarkSignalOrangeHighlight = Color(0x55FFFFFF)
val DarkSignalOrangeTint = Color(0x33F26830)

// Dark Brushed Graphite Secondary Keycap
val DarkKeycapTop = Color(0xFF383732)
val DarkKeycapBottom = Color(0xFF2B2A26)
val DarkKeycapBorder = Color(0xFF525048)
val DarkKeycapLip = Color(0xFF141412)

// Dark Danger / Delete Keycap
val DarkDangerTop = Color(0xFFE05247)
val DarkDangerBottom = Color(0xFFC2372C)
val DarkDangerBorder = Color(0xFF8E241C)
val DarkDangerLip = Color(0xFF5F140E)
val DarkDangerInk = Color(0xFFFF8A80)
val DarkDangerTint = Color(0x2BE05247)

// Dark Warning Box (Xiaomi / Missing TTS)
val DarkWarningFill = Color(0xFF332815)
val DarkWarningBorder = Color(0xFF9C7228)
val DarkWarningInk = Color(0xFFF5D491)

// Dark Hardware LEDs (vivid self-lit pips)
val DarkLedEmerald = Color(0xFF2ED47A)
val DarkLedEmeraldGlow = Color(0x662ED47A)
val DarkLedAmber = Color(0xFFF2A629)
val DarkLedAmberGlow = Color(0x66F2A629)
val DarkLedOrange = Color(0xFFFF6A2B)
val DarkLedOrangeGlow = Color(0x66FF6A2B)
val DarkLedRed = Color(0xFFFF5C52)
val DarkLedOff = Color(0xFF52504A)
val DarkLedRing = Color(0xFF10100E)

// Dark Printed Hardware Ink
val DarkInkPrimary = Color(0xFFF0EFEA)
val DarkInkSecondary = Color(0xFFC5C2B8)
val DarkInkMuted = Color(0xFF938F84)
val DarkSnackbarSurface = Color(0xFFEBE8E1)
val DarkSnackbarBorder = Color(0xFFB5B0A3)
val DarkSnackbarInk = Color(0xFF1E1D1A)
val DarkScrimOverlay = Color(0xA6000000)

@Immutable
data class TactileColors(
  val isDark: Boolean = false,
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
  val levelBandDarkTop: Color = LevelBandDarkTop,
  val levelBandDarkBottom: Color = LevelBandDarkBottom,
  val levelBandLightTop: Color = LevelBandLightTop,
  val levelBandLightBottom: Color = LevelBandLightBottom,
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
  val takeColors: List<Color> = TakeColors,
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

val LightTactileColors = TactileColors()

val DarkTactileColors =
  TactileColors(
    isDark = true,
    chassisTop = DarkChassisTop,
    chassisBottom = DarkChassisBottom,
    panelTop = DarkPanelTop,
    panelBottom = DarkPanelBottom,
    panelBorder = DarkPanelBorder,
    panelHighlight = DarkPanelHighlight,
    panelLip = DarkPanelLip,
    panelDropShadow = DarkPanelDropShadow,
    wellFill = DarkWellFill,
    wellFillSoft = DarkWellFillSoft,
    wellBorder = DarkWellBorder,
    wellInnerShadow = DarkWellInnerShadow,
    wellBottomHighlight = DarkWellBottomHighlight,
    lcdTop = DarkLcdTop,
    lcdBottom = DarkLcdBottom,
    lcdBorder = DarkLcdBorder,
    lcdInk = DarkLcdInk,
    lcdInkMuted = DarkLcdInkMuted,
    grooveDark = DarkGrooveDark,
    grooveLight = DarkGrooveLight,
    levelBandDarkTop = DarkLevelBandDarkTop,
    levelBandDarkBottom = DarkLevelBandDarkBottom,
    levelBandLightTop = DarkLevelBandLightTop,
    levelBandLightBottom = DarkLevelBandLightBottom,
    primaryTop = DarkSignalOrangeTop,
    primaryBottom = DarkSignalOrangeBottom,
    primaryBorder = DarkSignalOrangeBorder,
    primaryLip = DarkSignalOrangeLip,
    primaryHighlight = DarkSignalOrangeHighlight,
    primaryTint = DarkSignalOrangeTint,
    keycapTop = DarkKeycapTop,
    keycapBottom = DarkKeycapBottom,
    keycapBorder = DarkKeycapBorder,
    keycapLip = DarkKeycapLip,
    dangerTop = DarkDangerTop,
    dangerBottom = DarkDangerBottom,
    dangerBorder = DarkDangerBorder,
    dangerLip = DarkDangerLip,
    dangerInk = DarkDangerInk,
    dangerTint = DarkDangerTint,
    warningFill = DarkWarningFill,
    warningBorder = DarkWarningBorder,
    warningInk = DarkWarningInk,
    ledEmerald = DarkLedEmerald,
    ledEmeraldGlow = DarkLedEmeraldGlow,
    ledAmber = DarkLedAmber,
    ledAmberGlow = DarkLedAmberGlow,
    ledOrange = DarkLedOrange,
    ledOrangeGlow = DarkLedOrangeGlow,
    ledRed = DarkLedRed,
    ledOff = DarkLedOff,
    ledRing = DarkLedRing,
    inkPrimary = DarkInkPrimary,
    inkSecondary = DarkInkSecondary,
    inkMuted = DarkInkMuted,
    inkOnAccent = InkOnAccent,
    snackbarSurface = DarkSnackbarSurface,
    snackbarBorder = DarkSnackbarBorder,
    snackbarInk = DarkSnackbarInk,
    scrim = DarkScrimOverlay,
  )
