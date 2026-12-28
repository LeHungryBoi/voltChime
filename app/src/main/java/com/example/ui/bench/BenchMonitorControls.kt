package com.example.ui.bench

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AnnouncementInterval
import com.example.domain.STANDARD_BATTERY_STEPS
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.viewmodel.VoltChimeUiState
@Composable
internal fun StepKeybankPlate(state: VoltChimeUiState, onPreview: (Int) -> Unit) {
  val c = BenchTheme.colors
  val level = state.battery.level
  val ledColor =
    when {
      state.battery.isFull -> c.ledEmerald
      state.battery.isCharging -> c.ledAmber
      else -> c.ledOrange
    }
  BenchPlate(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
    BenchSilkHeader(title = "10% STEP GAUGE", trailing = "KEYBANK · J1–J10")
    BenchWell(cornerRadius = 9.dp, contentPadding = PaddingValues(8.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          STANDARD_BATTERY_STEPS.take(5).forEach { step ->
            StepKeycap(
              step = step,
              reached = (level ?: 0) >= step,
              ledColor = ledColor,
              onClick = { onPreview(step) },
              modifier = Modifier.weight(1f),
            )
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          STANDARD_BATTERY_STEPS.drop(5).forEach { step ->
            StepKeycap(
              step = step,
              reached = (level ?: 0) >= step,
              ledColor = ledColor,
              onClick = { onPreview(step) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StepKeycap(
  step: Int,
  reached: Boolean,
  ledColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val travel = if (pressed) 2.5.dp else 0.dp
  val shape = RoundedCornerShape(7.dp)
  val cd = stringResource(R.string.monitor_step_cd, step)
  Box(
    modifier = modifier.heightIn(min = 52.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 50.dp)
          .shadow(if (pressed) 1.dp else 2.5.dp, shape, false, c.plateBevelLo, c.plateBevelLo)
          .clip(shape)
          .background(c.keySkirt)
          .padding(bottom = 3.dp)
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 47.dp)
            .offset(y = travel)
            .clip(shape)
            .background(
              if (reached) {
                Brush.verticalGradient(listOf(c.keyTop, c.keyMid, c.keyBot))
              } else {
                Brush.verticalGradient(listOf(c.wellHi, c.wellBg))
              }
            )
            .border(1.dp, if (reached) c.keyBorder else c.plateBorder, shape)
            .testTag("step_key_$step")
            .semantics { contentDescription = cd }
            .clickable(
              interactionSource = interaction,
              indication = null,
              role = Role.Button,
              onClick = onClick,
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        BenchLed(color = if (reached) ledColor else c.ledOff, lit = reached, size = 8.dp)
        Spacer(modifier = Modifier.height(5.dp))
        Text(
          text = step.toString(),
          style =
            TextStyle(
              fontFamily = SpaceGroteskFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              lineHeight = 14.sp,
              letterSpacing = 0.2.sp,
            ),
          color = if (reached) c.keyText else c.silkMuted,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
internal fun MonitorSwitchBankPlate(
  state: VoltChimeUiState,
  sound: BenchSoundPlayer,
  onToggleMonitoring: (Boolean) -> Unit,
  onToggleDischarging: (Boolean) -> Unit,
  onToggleCharging: (Boolean) -> Unit,
  onTogglePaused: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  val settings = state.settings
  val serviceAlive = settings.monitoringEnabled && state.battery.serviceRunning
  BenchPlate(modifier = modifier, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)) {
    BenchSilkHeader(title = "MONITOR CONTROLS", trailing = "BANK A")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      SwitchCell(
        title = "MONITOR",
        sub = "MASTER",
        checked = settings.monitoringEnabled,
        testTag = "switch_master_monitor",
        onCheckedChange = { v ->
          sound.switchClack(v)
          onToggleMonitoring(v)
        },
        modifier = Modifier.weight(1f),
      )
      SwitchCell(
        title = "PAUSE",
        sub = "HOLD",
        checked = settings.paused,
        testTag = "switch_pause_voltchime",
        onCheckedChange = { v ->
          sound.switchClack(v)
          onTogglePaused(v)
        },
        modifier = Modifier.weight(1f),
      )
      SwitchCell(
        title = "DISCHARGE",
        sub = "OUTPUT",
        checked = settings.announceDischarging,
        testTag = "switch_announce_discharging",
        onCheckedChange = { v ->
          sound.switchClack(v)
          onToggleDischarging(v)
        },
        modifier = Modifier.weight(1f),
      )
      SwitchCell(
        title = "CHARGE",
        sub = "INPUT",
        checked = settings.announceCharging,
        testTag = "switch_announce_charging",
        onCheckedChange = { v ->
          sound.switchClack(v)
          onToggleCharging(v)
        },
        modifier = Modifier.weight(1f),
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        BenchLed(color = c.ledEmerald, lit = serviceAlive, size = 7.dp)
        Spacer(modifier = Modifier.width(5.dp))
        BenchFieldLabel(text = "SERVICE")
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        BenchLed(color = c.ledAmber, lit = state.isSilentOrDnd && settings.muteInSilentOrDnd, size = 7.dp)
        Spacer(modifier = Modifier.width(5.dp))
        BenchFieldLabel(text = "DND MUTE")
      }
    }
  }
}

@Composable
private fun SwitchCell(
  title: String,
  sub: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(7.dp))
        .background(
          Brush.verticalGradient(
            listOf(
              Color(0x33000000).copy(alpha = if (c.isDark) 0.2f else 0.06f),
              Color(0x04FFFFFF),
            )
          )
        )
        .border(1.dp, c.plateBorder.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
        .padding(vertical = 7.dp, horizontal = 3.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = title,
      style =
        TextStyle(
          fontFamily = SpaceGroteskFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 9.5.sp,
          letterSpacing = 0.4.sp,
        ),
      color = c.silkStrong,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = sub,
      style =
        TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Medium,
          fontSize = 7.5.sp,
          letterSpacing = 0.8.sp,
        ),
      color = c.silkDim,
      maxLines = 1,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = "I",
      style = TextStyle(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 8.sp),
      color = c.silkDim,
    )
    BenchBatSwitch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
    Text(
      text = "O",
      style = TextStyle(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 8.sp),
      color = c.silkDim,
    )
  }
}

@Composable
internal fun IntervalPlate(
  interval: AnnouncementInterval,
  previewStep: Int,
  sound: BenchSoundPlayer,
  onSelectInterval: (AnnouncementInterval) -> Unit,
  onTest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  val cycle = {
    sound.detent()
    onSelectInterval(if (interval == AnnouncementInterval.TEN) AnnouncementInterval.TWENTY else AnnouncementInterval.TEN)
  }
  BenchPlate(modifier = modifier, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
    BenchSilkHeader(title = "INTERVAL SELECT", trailing = "SW-10/20")
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(modifier = Modifier.size(width = 126.dp, height = 108.dp)) {
        Text(
          text = "10%",
          style = TextStyle(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp),
          color = if (interval == AnnouncementInterval.TEN) c.accentHi else c.silkMuted,
          modifier =
            Modifier
              .align(Alignment.TopStart)
              .clickable(role = Role.Button) {
                if (interval != AnnouncementInterval.TEN) {
                  sound.detent()
                  onSelectInterval(AnnouncementInterval.TEN)
                }
              }
              .padding(4.dp),
        )
        Text(
          text = "20%",
          style = TextStyle(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp),
          color = if (interval == AnnouncementInterval.TWENTY) c.accentHi else c.silkMuted,
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .clickable(role = Role.Button) {
                if (interval != AnnouncementInterval.TWENTY) {
                  sound.detent()
                  onSelectInterval(AnnouncementInterval.TWENTY)
                }
              }
              .padding(4.dp),
        )
        BenchIntervalKnob(
          intervalPercent = interval.percent,
          onCycle = cycle,
          modifier = Modifier.align(Alignment.BottomCenter).testTag("announcement_interval_segmented"),
        )
      }
      Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
        BenchMiniVfd(label = "STEP", value = "${interval.percent}%", valueSizeSp = 15f)
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    // Orange TEST bar
    val shape = RoundedCornerShape(7.dp)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 48.dp)
          .shadow(2.dp, shape, false, c.plateBevelLo, c.plateBevelLo)
          .clip(shape)
          .background(Brush.verticalGradient(listOf(c.accentHi, c.accent, c.accentLo)))
          .border(1.dp, c.accentBorder, shape)
          .clickable(role = Role.Button, onClick = onTest)
          .padding(horizontal = 12.dp, vertical = 10.dp)
          .testTag("test_announcement_button"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
        contentDescription = null,
        tint = Color(0xFFFFF8F1),
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "TEST",
        style =
          TextStyle(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 1.6.sp,
          ),
        color = Color(0xFFFFF8F1),
      )
      Spacer(modifier = Modifier.weight(1f))
      Text(
        text = "$previewStep%",
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            fontFeatureSettings = "tnum",
          ),
        color = Color(0xFFFFF8F1),
      )
    }
  }
}
