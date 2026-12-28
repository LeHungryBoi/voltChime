package com.example.ui.bench

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.OutputMode
import com.example.domain.STANDARD_BATTERY_STEPS
import com.example.domain.TtsLanguage
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.viewmodel.VoltChimeUiState
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
private fun benchOutputCode(state: VoltChimeUiState): String =
  when (state.settings.outputMode) {
    OutputMode.TTS -> if (state.settings.ttsLanguage == TtsLanguage.JA) "TTS:JA" else "TTS:EN"
    OutputMode.AUDIO_FILE -> if (state.settings.customAudioLabel != null) "FILE" else "CHIME"
    OutputMode.VOICE_PACK -> {
      val n = state.enabledVoicePacks.size
      if (n == 0) "TTS:EN" else "PK:" + n.toString().padStart(2, '0')
    }
  }

private fun nextBoundary(state: VoltChimeUiState): Int? {
  val lvl = state.battery.level ?: return null
  val step = state.settings.announcementInterval.percent
  return when {
    state.battery.isCharging && state.settings.announceCharging ->
      min(100, (floor(lvl / step.toFloat()).toInt() + 1) * step)
    !state.battery.isCharging && state.settings.announceDischarging -> {
      val down = ((lvl + step - 1) / step - 1) * step
      maxOf(10, down)
    }
    else -> lvl
  }
}

@Composable
internal fun VfdModule(state: VoltChimeUiState, modifier: Modifier = Modifier) {
  val c = BenchTheme.colors
  val battery = state.battery
  val levelText = battery.level?.toString() ?: "--"
  val battState =
    when {
      battery.level == null -> stringResource(R.string.monitor_battery_unknown)
      battery.isFull -> stringResource(R.string.monitor_battery_full)
      battery.isCharging -> stringResource(R.string.monitor_battery_charging)
      else -> stringResource(R.string.monitor_battery_discharging)
    }
  val sysState =
    when {
      state.settings.paused -> stringResource(R.string.monitor_status_paused)
      state.settings.monitoringEnabled && battery.serviceRunning -> stringResource(R.string.monitor_status_active)
      else -> stringResource(R.string.monitor_status_standby)
    }
  val next = nextBoundary(state)

  BenchPlate(modifier = modifier, contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 12.dp)) {
    BenchSilkHeader(title = "FLUORESCENT READOUT", trailing = "DP-01")
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .clip(RoundedCornerShape(7.dp))
          .background(
            Brush.radialGradient(
              colors = listOf(Color(0xFF2A1D08), Color(0xFF171005), Color(0xFF0B0803)),
            )
          )
          .drawBehind {
            // Fine phosphor scanline grid
            var y = 0f
            while (y < size.height) {
              drawLine(Color(0x09FFAF37), Offset(0f, y), Offset(size.width, y), 1f)
              y += 3f * density
            }
          }
          .border(1.dp, Color(0xFF08090A), RoundedCornerShape(7.dp))
          .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = battState,
            style =
              TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp,
                shadow = Shadow(Color(0xD9FF9E14), Offset.Zero, 10f),
              ),
            color = Color(0xFFFFC258),
            maxLines = 1,
          )
          if (battery.isCharging) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.Filled.Bolt,
              contentDescription = null,
              tint = Color(0xFFFFC258),
              modifier = Modifier.size(14.dp),
            )
          }
          Spacer(modifier = Modifier.weight(1f))
          Text(
            text = "OUT",
            style =
              TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 1.2.sp,
              ),
            color = Color(0x73FFB43C),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = benchOutputCode(state),
            style =
              TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
                shadow = Shadow(Color(0x99FF9E14), Offset.Zero, 8f),
              ),
            color = Color(0xFFFFC258),
            maxLines = 1,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          Box(contentAlignment = Alignment.BottomStart) {
            Text(
              text = "88",
              style = vfdDigitsStyle(Color(0x11FF9614)),
            )
            Text(
              text = levelText,
              style = vfdDigitsStyle(Color(0xFFFFB838)),
              modifier = Modifier.testTag("battery_level_readout"),
            )
          }
          Text(
            text = "%",
            style =
              TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                shadow = Shadow(Color(0xCCFF9614), Offset.Zero, 8f),
              ),
            color = Color(0xFFFFBA45),
            modifier = Modifier.padding(start = 3.dp, bottom = 10.dp),
          )
          Spacer(modifier = Modifier.weight(1f))
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = "NEXT",
              style =
                TextStyle(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 8.sp,
                  letterSpacing = 1.4.sp,
                ),
              color = Color(0x73FFB43C),
            )
            Row(verticalAlignment = Alignment.Bottom) {
              Text(
                text = next?.toString() ?: "--",
                style =
                  TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    fontFeatureSettings = "tnum",
                    shadow = Shadow(Color(0xBFFF9B0F), Offset.Zero, 8f),
                  ),
                color = Color(0xFFFFBA45),
              )
              Text(
                text = "%",
                style =
                  TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                  ),
                color = Color(0xB3FFBA45),
                modifier = Modifier.padding(start = 1.dp, bottom = 3.dp),
              )
            }
            Spacer(modifier = Modifier.height(3.dp))
            val paused = state.settings.paused
            Text(
              text = sysState,
              style =
                TextStyle(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 8.sp,
                  letterSpacing = 1.sp,
                ),
              color = if (paused) Color(0xFFFFD27A) else Color(0xFFFFBE50),
              modifier =
                Modifier
                  .border(
                    1.dp,
                    if (paused) Color(0xA6FFC850) else Color(0x52FFAF32),
                    RoundedCornerShape(3.dp),
                  )
                  .padding(horizontal = 5.dp, vertical = 2.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          val lvl = battery.level ?: 0
          STANDARD_BATTERY_STEPS.forEach { step ->
            val lit = lvl >= step
            Box(
              modifier =
                Modifier.weight(1f)
                  .height(9.dp)
                  .clip(RoundedCornerShape(2.dp))
                  .background(
                    if (lit) {
                      Brush.verticalGradient(listOf(Color(0xFFFFD074), Color(0xFFFF9E1B), Color(0xFFE67800)))
                    } else {
                      Brush.verticalGradient(listOf(Color(0x14FF9614), Color(0x14FF9614)))
                    }
                  )
                  .border(
                    0.75.dp,
                    if (lit) Color(0x59FFEBB4) else Color(0x14FF9614),
                    RoundedCornerShape(2.dp),
                  )
            )
          }
        }
      }
    }
  }
}

private fun vfdDigitsStyle(color: Color): TextStyle =
  TextStyle(
    fontFamily = JetBrainsMonoFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 54.sp,
    lineHeight = 58.sp,
    letterSpacing = (-2).sp,
    fontFeatureSettings = "tnum",
    shadow = Shadow(color = Color(0xCCFF9B0F), offset = Offset.Zero, blurRadius = 22f),
    color = color,
  )

@Composable
internal fun VuMeterModule(
  level: Int?,
  isCharging: Boolean,
  isFull: Boolean,
  kickTick: Int,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  val textMeasurer = rememberTextMeasurer()
  val target = (level ?: 0).toFloat()
  val needle = remember { Animatable(target) }
  LaunchedEffect(level) {
    needle.animateTo(target, spring(dampingRatio = 0.34f, stiffness = 110f))
  }
  LaunchedEffect(kickTick) {
    if (kickTick > 0) {
      needle.animateTo((needle.value + 18f).coerceAtMost(105f), tween(90))
      needle.animateTo(target, spring(dampingRatio = 0.34f, stiffness = 110f))
    }
  }
  val ledColor =
    when {
      isFull -> c.ledEmerald
      isCharging -> c.ledAmber
      else -> c.ledOrange
    }

  BenchPlate(modifier = modifier, contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)) {
    BenchSilkHeader(title = "ANALOG METER", trailing = "M-100")
    val dialShape = RoundedCornerShape(6.dp)
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(168.dp)
          .clip(dialShape)
          .background(
            Brush.radialGradient(
              colors = listOf(Color(0xFFF7F0DC), Color(0xFFEBE1C5), Color(0xFFD2C5A1)),
            )
          )
          .border(1.dp, Color(0xFF0D0E0C), dialShape)
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.86f
        val radius = min(w * 0.44f, h * 0.74f)
        val red = Color(0xFFC43326)
        val ink = Color(0xFF24211A)
        // Arc scale
        drawArc(
          color = ink,
          startAngle = -90f - 56f,
          sweepAngle = 112f,
          useCenter = false,
          topLeft = Offset(cx - radius, cy - radius),
          size = Size(radius * 2f, radius * 2f),
          style = Stroke(width = 2.2f),
        )
        // Amber low zone and red high zone
        drawArc(
          color = Color(0xBFD98014),
          startAngle = -90f - 56f,
          sweepAngle = 11.2f,
          useCenter = false,
          topLeft = Offset(cx - radius * 1.02f, cy - radius * 1.02f),
          size = Size(radius * 2.04f, radius * 2.04f),
          style = Stroke(width = 3.5f),
        )
        drawArc(
          color = red,
          startAngle = -90f + 39.2f,
          sweepAngle = 16.8f,
          useCenter = false,
          topLeft = Offset(cx - radius * 1.02f, cy - radius * 1.02f),
          size = Size(radius * 2.04f, radius * 2.04f),
          style = Stroke(width = 5f),
        )
        // Ticks every 2%, numbered every 10%
        for (v in 0..100 step 2) {
          val angle = Math.toRadians((-56f + v * 1.12f).toDouble())
          val major = v % 10 == 0
          val r1 = if (major) radius * 0.91f else radius * 0.95f
          val r2 = radius
          val hot = v <= 10 || v >= 85
          drawLine(
            color = if (hot) red else ink,
            start = Offset(cx + r1 * sin(angle).toFloat(), cy - r1 * cos(angle).toFloat()),
            end = Offset(cx + r2 * sin(angle).toFloat(), cy - r2 * cos(angle).toFloat()),
            strokeWidth = if (major) 2.4f else 1.2f,
          )
          if (major) {
            val labelR = radius * 0.78f
            val lx = cx + labelR * sin(angle).toFloat()
            val ly = cy - labelR * cos(angle).toFloat()
            val layout =
              textMeasurer.measure(
                text = v.toString(),
                style =
                  TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    color = if (hot) Color(0xFFB52B1F) else Color(0xFF2A271F),
                  ),
              )
            drawText(
              textLayoutResult = layout,
              topLeft = Offset(lx - layout.size.width / 2f, ly - layout.size.height / 2f),
            )
          }
        }
        // Needle (pivot at cx,cy; 0% = -56 deg)
        val angleDeg = -56f + needle.value * 1.12f
        val needleLen = radius * 0.98f
        val rad = Math.toRadians(angleDeg.toDouble())
        val tip = Offset(cx + needleLen * sin(rad).toFloat(), cy - needleLen * cos(rad).toFloat())
        drawLine(
          brush = Brush.linearGradient(listOf(Color(0xFF3A362C), Color(0xFF14120E)), start = Offset(cx, cy), end = tip),
          start = Offset(cx, cy),
          end = tip,
          strokeWidth = 3.2f,
        )
        // Pivot cap
        drawCircle(color = Color(0xFF1A1916), radius = radius * 0.07f, center = Offset(cx, cy))
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0xFF5B5850), Color(0xFF2C2B26), Color(0xFF131311)),
              center = Offset(cx - radius * 0.02f, cy - radius * 0.02f),
              radius = radius * 0.09f,
            ),
          radius = radius * 0.05f,
          center = Offset(cx, cy),
        )
        // Glass reflection
        drawRect(
          brush =
            Brush.verticalGradient(
              colors = listOf(Color(0x24FFFFFF), Color.Transparent),
              startY = 0f,
              endY = h * 0.45f,
            ),
          size = Size(w, h * 0.45f),
        )
      }
      Column(
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "VOLTCHIME",
          style =
            TextStyle(
              fontFamily = SpaceGroteskFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              letterSpacing = 2.2.sp,
            ),
          color = Color(0xFF2A271F),
        )
        Text(
          text = "CHARGE · %",
          style =
            TextStyle(
              fontFamily = JetBrainsMonoFamily,
              fontSize = 7.5.sp,
              letterSpacing = 1.6.sp,
            ),
          color = Color(0xFF5D5644),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      BenchFieldLabel(text = "ZERO")
      Row(verticalAlignment = Alignment.CenterVertically) {
        BenchLed(color = ledColor, lit = level != null, size = 7.dp)
        Spacer(modifier = Modifier.width(5.dp))
        BenchFieldLabel(text = "CLASS 1.5")
      }
    }
  }
}
