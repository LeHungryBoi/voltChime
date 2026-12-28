package com.example.ui.bench

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AnnouncementInterval
import com.example.domain.BatteryTriggerEvaluator
import com.example.ui.theme.SpaceGroteskFamily
import com.example.viewmodel.VoltChimeUiState
@Composable
fun BenchMonitorScreen(
  state: VoltChimeUiState,
  sound: BenchSoundPlayer,
  onToggleMonitoring: (Boolean) -> Unit,
  onToggleDischarging: (Boolean) -> Unit,
  onToggleCharging: (Boolean) -> Unit,
  onSelectInterval: (AnnouncementInterval) -> Unit,
  onPreviewStep: (Int) -> Unit,
  onTogglePaused: (Boolean) -> Unit,
  onOpenXiaomiGuide: () -> Unit,
  onDismissXiaomiBanner: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var kickTick by remember { mutableIntStateOf(0) }
  val previewStep = BatteryTriggerEvaluator.nearestPreviewStep(state.battery.level)
  val triggerPreview: (Int) -> Unit = { step ->
    sound.keyClick()
    kickTick++
    onPreviewStep(step)
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (
      state.isXiaomiDevice &&
        !state.settings.xiaomiBannerDismissed &&
        !state.setupStatus.isCoreSetupComplete
    ) {
      item(key = "xiaomi_banner") {
        BenchXiaomiBanner(onOpenGuide = onOpenXiaomiGuide, onDismiss = onDismissXiaomiBanner)
      }
    }

    item(key = "hero") {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= 480.dp) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            VfdModule(state = state, modifier = Modifier.weight(1.15f))
            VuMeterModule(
              level = state.battery.level,
              isCharging = state.battery.isCharging,
              isFull = state.battery.isFull,
              kickTick = kickTick,
              modifier = Modifier.weight(1f),
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            VfdModule(state = state, modifier = Modifier.fillMaxWidth())
            VuMeterModule(
              level = state.battery.level,
              isCharging = state.battery.isCharging,
              isFull = state.battery.isFull,
              kickTick = kickTick,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    }

    item(key = "step_keybank") {
      StepKeybankPlate(
        state = state,
        onPreview = triggerPreview,
      )
    }

    item(key = "controls") {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val switchBank = @Composable { mod: Modifier ->
          MonitorSwitchBankPlate(
            state = state,
            sound = sound,
            onToggleMonitoring = onToggleMonitoring,
            onToggleDischarging = onToggleDischarging,
            onToggleCharging = onToggleCharging,
            onTogglePaused = onTogglePaused,
            modifier = mod,
          )
        }
        val intervalPlate = @Composable { mod: Modifier ->
          IntervalPlate(
            interval = state.settings.announcementInterval,
            previewStep = previewStep,
            sound = sound,
            onSelectInterval = onSelectInterval,
            onTest = { triggerPreview(previewStep) },
            modifier = mod,
          )
        }
        if (maxWidth >= 480.dp) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            switchBank(Modifier.weight(1.15f))
            intervalPlate(Modifier.weight(1f))
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            switchBank(Modifier.fillMaxWidth())
            intervalPlate(Modifier.fillMaxWidth())
          }
        }
      }
    }

    if (state.settings.monitoringEnabled && !state.battery.serviceRunning) {
      item(key = "service_down") {
        BenchNoticePlate(
          title = stringResource(R.string.monitor_service_down_title),
          body = stringResource(R.string.monitor_service_down_desc),
          actionText = stringResource(R.string.monitor_service_restart),
          onAction = {
            sound.switchClack(true)
            onToggleMonitoring(true)
          },
          testTag = "restart_monitor_button",
        )
      }
    }
    if (state.settings.paused) {
      item(key = "paused_note") {
        BenchNoticePlate(
          title = stringResource(R.string.monitor_paused_note),
          body = null,
        )
      }
    }
    if (state.isSilentOrDnd && state.settings.muteInSilentOrDnd) {
      item(key = "silent_note") {
        BenchNoticePlate(
          title = stringResource(R.string.monitor_silent_note),
          body = null,
        )
      }
    }
  }
}

@Composable
private fun BenchXiaomiBanner(onOpenGuide: () -> Unit, onDismiss: () -> Unit) {
  val c = BenchTheme.colors
  BenchPlate(
    modifier = Modifier.border(1.dp, c.ledAmber.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
    contentPadding = PaddingValues(12.dp),
  ) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
      Icon(
        imageVector = Icons.Filled.WarningAmber,
        contentDescription = null,
        tint = c.ledAmber,
        modifier = Modifier.padding(top = 2.dp).size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        BenchLabel(text = stringResource(R.string.monitor_xiaomi_banner_title), sizeSp = 14f)
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = stringResource(R.string.monitor_xiaomi_banner_desc),
          style = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 11.5.sp, lineHeight = 16.sp),
          color = c.silkMuted,
        )
      }
      IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
        Text("×", color = c.silkMuted, style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold))
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    BenchKeycapButton(
      text = stringResource(R.string.monitor_xiaomi_banner_action),
      onClick = onOpenGuide,
      variant = BenchKeycapVariant.ACCENT,
      modifier = Modifier.fillMaxWidth().testTag("open_xiaomi_guide_button"),
    )
  }
}

@Composable
private fun BenchNoticePlate(
  title: String,
  body: String?,
  actionText: String? = null,
  onAction: (() -> Unit)? = null,
  testTag: String? = null,
) {
  val c = BenchTheme.colors
  BenchPlate(contentPadding = PaddingValues(12.dp)) {
    BenchLabel(text = title, color = c.ledAmber, sizeSp = 13f, maxLines = 2)
    if (!body.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = body,
        style = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 11.5.sp, lineHeight = 16.sp),
        color = c.silkMuted,
      )
    }
    if (actionText != null && onAction != null) {
      Spacer(modifier = Modifier.height(8.dp))
      BenchKeycapButton(
        text = actionText,
        onClick = onAction,
        modifier = Modifier.fillMaxWidth().let { if (testTag != null) it.testTag(testTag) else it },
      )
    }
  }
}

