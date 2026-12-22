package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AnnouncementEvent
import com.example.domain.AnnouncementInterval
import com.example.domain.BatteryTriggerEvaluator
import com.example.domain.OutputMode
import com.example.domain.STANDARD_BATTERY_STEPS
import com.example.domain.TtsLanguage
import com.example.ui.components.LedIndicator
import com.example.ui.components.TactileBadge
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileButtonVariant
import com.example.ui.components.TactileDivider
import com.example.ui.components.TactileFormatters
import com.example.ui.components.TactilePanel
import com.example.ui.components.TactileSectionHeader
import com.example.ui.components.TactileSettingRow
import com.example.ui.components.TactileSegmentedControl
import com.example.ui.components.TactileSwitch
import com.example.ui.components.TactileWell
import com.example.ui.theme.VoltChimeTheme
import com.example.viewmodel.VoltChimeUiState

@Composable
fun MonitorScreen(
  state: VoltChimeUiState,
  onToggleMonitoring: (Boolean) -> Unit,
  onToggleDischarging: (Boolean) -> Unit,
  onToggleCharging: (Boolean) -> Unit,
  onSelectInterval: (AnnouncementInterval) -> Unit,
  onPreviewStep: (Int) -> Unit,
  onClearLog: () -> Unit,
  onTogglePaused: (Boolean) -> Unit,
  onOpenXiaomiGuide: () -> Unit,
  onDismissXiaomiBanner: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    if (
      state.isXiaomiDevice &&
        !state.settings.xiaomiBannerDismissed &&
        !state.setupStatus.isCoreSetupComplete
    ) {
      item(key = "xiaomi_banner") {
        XiaomiNoticeBanner(onOpenGuide = onOpenXiaomiGuide, onDismiss = onDismissXiaomiBanner)
      }
    }

    item(key = "lcd_hero") { BatteryLcdPanel(state = state) }

    item(key = "step_gauge") {
      StepGaugePanel(
        currentLevel = state.battery.level,
        isCharging = state.battery.isCharging,
        isFull = state.battery.isFull,
        onPreviewStep = onPreviewStep,
      )
    }

    item(key = "controls") {
      MonitorControlsPanel(
        state = state,
        onToggleMonitoring = onToggleMonitoring,
        onToggleDischarging = onToggleDischarging,
        onToggleCharging = onToggleCharging,
        onTogglePaused = onTogglePaused,
        onSelectInterval = onSelectInterval,
        onPreviewStep = onPreviewStep,
      )
    }

    item(key = "activity_log") {
      RecentActivityPanel(events = state.recentEvents, onClear = onClearLog)
    }
  }
}

@Composable
private fun XiaomiNoticeBanner(onOpenGuide: () -> Unit, onDismiss: () -> Unit) {
  val t = VoltChimeTheme.tactile
  TactilePanel(
    containerTop = t.warningFill,
    containerBottom = t.warningFill,
    borderColor = t.warningBorder,
    contentPadding = PaddingValues(14.dp),
  ) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
      Icon(
        imageVector = Icons.Filled.WarningAmber,
        contentDescription = null,
        tint = t.warningInk,
        modifier = Modifier.padding(top = 2.dp).size(20.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.monitor_xiaomi_banner_title),
          style = MaterialTheme.typography.titleMedium,
          color = t.warningInk,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.monitor_xiaomi_banner_desc),
          style = MaterialTheme.typography.bodySmall,
          color = t.warningInk,
        )
      }
      IconButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("dismiss_xiaomi_banner_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = stringResource(R.string.monitor_xiaomi_banner_dismiss_cd),
          tint = t.warningInk,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
    TactileButton(
      text = stringResource(R.string.monitor_xiaomi_banner_action),
      onClick = onOpenGuide,
      variant = TactileButtonVariant.SECONDARY,
      modifier = Modifier.fillMaxWidth().testTag("open_xiaomi_guide_button"),
    )
  }
}

@Composable
private fun BatteryLcdPanel(state: VoltChimeUiState) {
  val t = VoltChimeTheme.tactile
  val battery = state.battery
  val levelText = battery.level?.toString() ?: "--"

  val (stateLabelRes, stateLed) =
    when {
      battery.level == null -> R.string.monitor_battery_unknown to t.ledOff
      battery.isFull -> R.string.monitor_battery_full to t.ledEmerald
      battery.isCharging -> R.string.monitor_battery_charging to t.ledAmber
      else -> R.string.monitor_battery_discharging to t.ledOrange
    }

  val outputLabel =
    when (state.settings.outputMode) {
      OutputMode.TTS ->
        if (state.settings.ttsLanguage == TtsLanguage.JA) stringResource(R.string.mode_tts_short_ja)
        else stringResource(R.string.mode_tts_short_en)
      OutputMode.AUDIO_FILE -> stringResource(R.string.mode_audio_file_short)
      OutputMode.VOICE_PACK -> {
        val packs = state.enabledVoicePacks
        when {
          packs.isEmpty() -> stringResource(R.string.mode_pack_none_short)
          packs.size == 1 -> stringResource(R.string.mode_pack_short, packs.first().name)
          else -> stringResource(R.string.mode_pack_multi_short, packs.size)
        }
      }
    }

  TactilePanel(contentPadding = PaddingValues(14.dp)) {
    TactileWell(
      isLcd = true,
      cornerRadius = 11.dp,
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            LedIndicator(
              color = stateLed,
              glowColor = stateLed.copy(alpha = 0.45f),
              size = 8.dp,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(stateLabelRes),
              style = MaterialTheme.typography.labelMedium,
              color = t.lcdInk,
            )
          }
          if (battery.isCharging) {
            Icon(
              imageVector = Icons.Filled.Bolt,
              contentDescription = null,
              tint = t.lcdInk,
              modifier = Modifier.size(16.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.Bottom) {
            Text(
              text = levelText,
              style = MaterialTheme.typography.displayLarge,
              color = t.lcdInk,
              modifier = Modifier.testTag("battery_level_readout"),
            )
            Text(
              text = stringResource(R.string.monitor_label_percent_unit),
              style = MaterialTheme.typography.displaySmall,
              color = t.lcdInkMuted,
              modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
            )
          }

          Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.padding(bottom = 8.dp).weight(1f, fill = false).padding(start = 12.dp),
          ) {
            Text(
              text = stringResource(R.string.monitor_label_output),
              style = MaterialTheme.typography.labelSmall,
              color = t.lcdInkMuted,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(5.dp))
                  .background(t.lcdTop)
                  .border(1.dp, t.lcdBorder, RoundedCornerShape(5.dp))
                  .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
              Text(
                text = outputLabel,
                style = MaterialTheme.typography.labelMedium,
                color = t.lcdInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        // Continuous 10-bar hardware VU meter strip inside the LCD glass
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          val level = battery.level ?: 0
          val litColor =
            when {
              battery.isFull -> t.ledEmerald
              battery.isCharging -> t.ledAmber
              else -> t.primaryBottom
            }
          STANDARD_BATTERY_STEPS.forEach { step ->
            val lit = level >= step
            val barShape = RoundedCornerShape(3.dp)
            Box(
              modifier =
                Modifier.weight(1f)
                  .height(12.dp)
                  .clip(barShape)
                  .background(if (lit) litColor else t.lcdBorder.copy(alpha = 0.4f))
                  .border(0.75.dp, if (lit) t.lcdInk.copy(alpha = 0.35f) else t.lcdBorder, barShape)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StepGaugePanel(
  currentLevel: Int?,
  isCharging: Boolean,
  isFull: Boolean,
  onPreviewStep: (Int) -> Unit,
) {
  val t = VoltChimeTheme.tactile
  val topRow = STANDARD_BATTERY_STEPS.take(5)
  val bottomRow = STANDARD_BATTERY_STEPS.drop(5)
  val activeLed =
    when {
      isFull -> t.ledEmerald
      isCharging -> t.ledAmber
      else -> t.ledOrange
    }

  TactilePanel(contentPadding = PaddingValues(14.dp)) {
    TactileSectionHeader(
      title = stringResource(R.string.monitor_steps_title),
      trailing = {
        Text(
          text = stringResource(R.string.monitor_steps_hint),
          style = MaterialTheme.typography.bodySmall,
          color = t.inkMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
    )
    Spacer(modifier = Modifier.height(10.dp))
    TactileWell(cornerRadius = 10.dp, contentPadding = PaddingValues(8.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StepKeyRow(
          steps = topRow,
          currentLevel = currentLevel,
          activeLed = activeLed,
          onPreviewStep = onPreviewStep,
        )
        StepKeyRow(
          steps = bottomRow,
          currentLevel = currentLevel,
          activeLed = activeLed,
          onPreviewStep = onPreviewStep,
        )
      }
    }
  }
}

@Composable
private fun StepKeyRow(
  steps: List<Int>,
  currentLevel: Int?,
  activeLed: Color,
  onPreviewStep: (Int) -> Unit,
) {
  val t = VoltChimeTheme.tactile
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    steps.forEach { step ->
      val reached = (currentLevel ?: 0) >= step
      val cd = stringResource(R.string.monitor_step_cd, step)
      val shape = RoundedCornerShape(8.dp)
      Column(
        modifier =
          Modifier.weight(1f)
            .heightIn(min = 48.dp)
            .testTag("step_key_$step")
            .shadow(if (reached) 2.dp else 1.dp, shape, false, t.panelDropShadow, t.panelDropShadow)
            .clip(shape)
            .background(
              if (reached) Brush.verticalGradient(listOf(t.keycapTop, t.keycapBottom))
              else Brush.verticalGradient(listOf(t.wellFillSoft, t.wellFill))
            )
            .border(1.dp, if (reached) t.keycapBorder else t.wellBorder, shape)
            .semantics { contentDescription = cd }
            .clickable(role = Role.Button) { onPreviewStep(step) }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        LedIndicator(
          color = if (reached) activeLed else t.ledOff.copy(alpha = 0.7f),
          glowColor = if (reached) activeLed.copy(alpha = 0.35f) else Color.Transparent,
          size = 7.dp,
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
          text = "$step%",
          style = MaterialTheme.typography.labelMedium,
          color = if (reached) t.inkPrimary else t.inkMuted,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun MonitorControlsPanel(
  state: VoltChimeUiState,
  onToggleMonitoring: (Boolean) -> Unit,
  onToggleDischarging: (Boolean) -> Unit,
  onToggleCharging: (Boolean) -> Unit,
  onTogglePaused: (Boolean) -> Unit,
  onSelectInterval: (AnnouncementInterval) -> Unit,
  onPreviewStep: (Int) -> Unit,
) {
  val t = VoltChimeTheme.tactile
  val settings = state.settings
  val previewStep = BatteryTriggerEvaluator.nearestPreviewStep(state.battery.level)
  val isMonitorOn = settings.monitoringEnabled && state.battery.serviceRunning

  TactilePanel(contentPadding = PaddingValues(16.dp)) {
    TactileSectionHeader(
      title = stringResource(R.string.monitor_controls_title),
      ledColor = if (isMonitorOn) t.ledEmerald else t.ledOff,
    )
    Spacer(modifier = Modifier.height(10.dp))

    TactileSettingRow(
      title = stringResource(R.string.monitor_master_title),
      description = stringResource(R.string.monitor_master_desc),
      trailing = {
        TactileSwitch(
          checked = settings.monitoringEnabled,
          onCheckedChange = onToggleMonitoring,
          activeLedColor = t.ledEmerald,
          modifier = Modifier.testTag("switch_master_monitor"),
        )
      },
    )

    TactileDivider(modifier = Modifier.padding(vertical = 10.dp))

    TactileSettingRow(
      title = stringResource(R.string.monitor_pause_title),
      description = stringResource(R.string.monitor_pause_desc),
      trailing = {
        TactileSwitch(
          checked = settings.paused,
          onCheckedChange = onTogglePaused,
          activeLedColor = t.ledAmber,
          modifier = Modifier.testTag("switch_pause_voltchime"),
        )
      },
    )

    TactileDivider(modifier = Modifier.padding(vertical = 10.dp))

    TactileSettingRow(
      title = stringResource(R.string.monitor_discharge_title),
      description =
        stringResource(
          R.string.monitor_discharge_desc,
          settings.announcementInterval.percent,
        ),
      trailing = {
        TactileSwitch(
          checked = settings.announceDischarging,
          onCheckedChange = onToggleDischarging,
          activeLedColor = t.ledOrange,
          modifier = Modifier.testTag("switch_announce_discharging"),
        )
      },
    )

    TactileDivider(modifier = Modifier.padding(vertical = 10.dp))

    TactileSettingRow(
      title = stringResource(R.string.monitor_charge_title),
      description =
        stringResource(
          R.string.monitor_charge_desc,
          settings.announcementInterval.percent,
        ),
      trailing = {
        TactileSwitch(
          checked = settings.announceCharging,
          onCheckedChange = onToggleCharging,
          activeLedColor = t.ledAmber,
          modifier = Modifier.testTag("switch_announce_charging"),
        )
      },
    )

    TactileDivider(modifier = Modifier.padding(vertical = 12.dp))

    Text(
      text = stringResource(R.string.monitor_interval_title),
      style = MaterialTheme.typography.titleMedium,
      color = t.inkPrimary,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = stringResource(R.string.monitor_interval_desc),
      style = MaterialTheme.typography.bodySmall,
      color = t.inkMuted,
    )
    Spacer(modifier = Modifier.height(8.dp))
    TactileSegmentedControl(
      options =
        listOf(
          AnnouncementInterval.TEN to stringResource(R.string.monitor_interval_10),
          AnnouncementInterval.TWENTY to stringResource(R.string.monitor_interval_20),
        ),
      selected = settings.announcementInterval,
      onSelect = onSelectInterval,
      modifier = Modifier.testTag("announcement_interval_segmented"),
    )

    TactileDivider(modifier = Modifier.padding(vertical = 12.dp))

    TactileButton(
      text = stringResource(R.string.monitor_test_button, previewStep),
      onClick = { onPreviewStep(previewStep) },
      variant = TactileButtonVariant.PRIMARY,
      leadingIcon = Icons.AutoMirrored.Filled.VolumeUp,
      modifier = Modifier.fillMaxWidth().testTag("test_announcement_button"),
    )

    if (settings.monitoringEnabled && !state.battery.serviceRunning) {
      Spacer(modifier = Modifier.height(10.dp))
      TactileWell(softFill = true, cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.WarningAmber,
              contentDescription = null,
              tint = t.warningInk,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.monitor_service_down_title),
              style = MaterialTheme.typography.titleMedium,
              color = t.warningInk,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.monitor_service_down_desc),
            style = MaterialTheme.typography.bodySmall,
            color = t.inkSecondary,
          )
          Spacer(modifier = Modifier.height(8.dp))
          TactileButton(
            text = stringResource(R.string.monitor_service_restart),
            onClick = { onToggleMonitoring(true) },
            variant = TactileButtonVariant.SECONDARY,
            modifier = Modifier.fillMaxWidth().testTag("restart_monitor_button"),
          )
        }
      }
    }

    if (settings.paused) {
      Spacer(modifier = Modifier.height(10.dp))
      TactileWell(softFill = true, cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
        Text(
          text = stringResource(R.string.monitor_paused_note),
          style = MaterialTheme.typography.bodySmall,
          color = t.warningInk,
        )
      }
    }

    if (state.isSilentOrDnd && settings.muteInSilentOrDnd) {
      Spacer(modifier = Modifier.height(10.dp))
      TactileWell(softFill = true, cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeOff,
            contentDescription = null,
            tint = t.inkSecondary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.monitor_silent_note),
            style = MaterialTheme.typography.bodySmall,
            color = t.inkSecondary,
          )
        }
      }
    }
  }
}

@Composable
private fun RecentActivityPanel(events: List<AnnouncementEvent>, onClear: () -> Unit) {
  val t = VoltChimeTheme.tactile
  TactilePanel(contentPadding = PaddingValues(16.dp)) {
    TactileSectionHeader(
      title = stringResource(R.string.monitor_log_title),
      trailing =
        if (events.isNotEmpty()) {
          {
            TactileButton(
              text = stringResource(R.string.monitor_log_clear),
              onClick = onClear,
              compact = true,
              modifier = Modifier.width(86.dp).testTag("clear_log_button"),
            )
          }
        } else null,
    )
    Spacer(modifier = Modifier.height(10.dp))
    TactileWell(cornerRadius = 10.dp, contentPadding = PaddingValues(10.dp)) {
      if (events.isEmpty()) {
        Text(
          text = stringResource(R.string.monitor_log_empty),
          style = MaterialTheme.typography.bodySmall,
          color = t.inkMuted,
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          events.take(8).forEach { event -> EventLogRow(event = event) }
        }
      }
    }
  }
}

@Composable
private fun EventLogRow(event: AnnouncementEvent) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(7.dp)
  val tagRes =
    when {
      event.wasMuted -> R.string.monitor_log_entry_muted
      event.usedTtsFallback -> R.string.monitor_log_entry_fallback
      event.isPreview -> R.string.monitor_log_entry_preview
      else -> R.string.monitor_log_entry_auto
    }
  val ledColor =
    when {
      event.wasMuted -> t.ledOff
      event.usedTtsFallback -> t.ledAmber
      event.isPreview -> t.ledOrange
      else -> t.ledEmerald
    }

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(t.panelTop)
        .border(1.dp, t.panelBorder, shape)
        .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    LedIndicator(color = ledColor, size = 7.dp)
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = TactileFormatters.formatClock(event.timestampMs),
      style = MaterialTheme.typography.labelSmall,
      color = t.inkMuted,
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = "${event.level}%",
      style = MaterialTheme.typography.labelMedium,
      color = t.inkPrimary,
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = event.sourceLabel,
      style = MaterialTheme.typography.bodySmall,
      color = t.inkSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Spacer(modifier = Modifier.width(6.dp))
    TactileBadge(text = stringResource(tagRes))
  }
}
