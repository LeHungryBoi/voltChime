package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BatteryOptimizationStatus
import com.example.domain.TtsAvailability
import com.example.domain.XiaomiSetupStatus
import com.example.platform.SystemSettingsTarget
import com.example.ui.theme.VoltChimeTheme

/**
 * Interactive Xiaomi / HyperOS reliability checklist displayed in Settings.
 * Battery optimization, notifications, and TTS availability auto-refresh every time the user
 * returns to the app; Autostart and Recents lock provide honest manual checkboxes because
 * MIUI/HyperOS does not expose them through a reliable public API.
 */
@Composable
fun XiaomiSetupPanel(
  isXiaomiDevice: Boolean,
  setupStatus: XiaomiSetupStatus,
  onOpenSettings: (SystemSettingsTarget) -> Unit,
  onToggleAutostartConfirmed: (Boolean) -> Unit,
  onToggleRecentsConfirmed: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile

  val autostartLed = if (setupStatus.autostartConfirmed) t.ledEmerald else t.ledOff
  val batteryLed =
    when (setupStatus.batteryOptimization) {
      BatteryOptimizationStatus.UNRESTRICTED -> t.ledEmerald
      BatteryOptimizationStatus.OPTIMIZED -> t.ledAmber
      BatteryOptimizationStatus.RESTRICTED -> t.ledRed
    }
  val notifLed = if (setupStatus.notificationsEnabled) t.ledEmerald else t.ledAmber
  val ttsLed =
    when (setupStatus.ttsAvailability) {
      TtsAvailability.AVAILABLE -> t.ledEmerald
      TtsAvailability.CHECKING -> t.ledOff
      TtsAvailability.MISSING_DATA, TtsAvailability.UNAVAILABLE -> t.ledAmber
    }
  val recentsLed = if (setupStatus.recentsConfirmed) t.ledEmerald else t.ledOff

  TactilePanel(
    borderColor =
      when {
        isXiaomiDevice && !setupStatus.isCoreSetupComplete -> t.warningBorder
        setupStatus.isCoreSetupComplete -> t.ledEmerald.copy(alpha = 0.75f)
        else -> t.panelBorder
      },
    contentPadding = PaddingValues(16.dp),
    modifier = modifier.testTag("xiaomi_setup_panel"),
  ) {
    TactileSectionHeader(
      title = stringResource(R.string.settings_xiaomi_title),
      ledColor =
        when {
          setupStatus.isCoreSetupComplete -> t.ledEmerald
          isXiaomiDevice -> t.ledAmber
          else -> t.ledOff
        },
      trailing = {
        TactileBadge(
          text =
            stringResource(
              when {
                setupStatus.isCoreSetupComplete -> R.string.settings_xiaomi_status_complete
                isXiaomiDevice -> R.string.settings_xiaomi_detected
                else -> R.string.settings_xiaomi_generic
              }
            ),
          ledColor =
            when {
              setupStatus.isCoreSetupComplete -> t.ledEmerald
              isXiaomiDevice -> t.ledAmber
              else -> null
            },
          backgroundColor =
            if (isXiaomiDevice && !setupStatus.isCoreSetupComplete) t.warningFill else t.wellFillSoft,
          borderColor =
            if (isXiaomiDevice && !setupStatus.isCoreSetupComplete) t.warningBorder else t.wellBorder,
          textColor =
            if (isXiaomiDevice && !setupStatus.isCoreSetupComplete) t.warningInk else t.inkSecondary,
        )
      },
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = stringResource(R.string.settings_xiaomi_desc),
      style = MaterialTheme.typography.bodySmall,
      color = t.inkMuted,
    )
    Spacer(modifier = Modifier.height(10.dp))

    // Recessed live status summary bar (auto-updated on ON_RESUME)
    TactileWell(
      softFill = true,
      cornerRadius = 9.dp,
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
      modifier = Modifier.fillMaxWidth().testTag("xiaomi_summary_bar"),
    ) {
      Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(autostartLed, batteryLed, notifLed, ttsLed, recentsLed).forEach { color ->
              LedIndicator(
                color = color,
                glowColor = if (color == t.ledEmerald) t.ledEmeraldGlow else Color.Transparent,
                size = 8.dp,
              )
            }
          }
          TactileBadge(
            text =
              stringResource(
                R.string.settings_xiaomi_summary_counts,
                setupStatus.verifiedAutoCount,
                setupStatus.confirmedManualCount,
              )
          )
        }
        setupStatus.lastCheckedAtMs?.let { ts ->
          Text(
            text = stringResource(R.string.settings_xiaomi_last_checked, TactileFormatters.formatClock(ts)),
            style = MaterialTheme.typography.labelSmall,
            color = t.inkMuted,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // 1. Autostart (unverifiable on HyperOS -> manual checkbox + Open button)
    ChecklistStepRow(
      title = stringResource(R.string.settings_xiaomi_autostart_title),
      description = stringResource(R.string.settings_xiaomi_autostart_desc),
      badgeText =
        stringResource(
          if (setupStatus.autostartConfirmed) R.string.settings_xiaomi_badge_confirmed
          else R.string.settings_xiaomi_badge_manual
        ),
      badgeLed = autostartLed,
      buttonTag = "xiaomi_autostart_button",
      onOpen = { onOpenSettings(SystemSettingsTarget.XIAOMI_AUTOSTART) },
      manualCheckbox = {
        TactileCheckbox(
          checked = setupStatus.autostartConfirmed,
          onCheckedChange = onToggleAutostartConfirmed,
          contentDescription = stringResource(R.string.settings_xiaomi_autostart_check_cd),
          modifier = Modifier.testTag("checkbox_xiaomi_autostart"),
        )
      },
    )

    TactileDivider(modifier = Modifier.padding(vertical = 8.dp))

    // 2. Battery Saver (auto-checked via PowerManager + ActivityManager)
    val batteryBadgeRes =
      when (setupStatus.batteryOptimization) {
        BatteryOptimizationStatus.UNRESTRICTED -> R.string.settings_xiaomi_badge_unrestricted
        BatteryOptimizationStatus.OPTIMIZED -> R.string.settings_xiaomi_badge_optimized
        BatteryOptimizationStatus.RESTRICTED -> R.string.settings_xiaomi_badge_restricted
      }
    ChecklistStepRow(
      title = stringResource(R.string.settings_xiaomi_battery_title),
      description =
        stringResource(
          if (isXiaomiDevice) R.string.settings_xiaomi_battery_desc_hyperos
          else R.string.settings_xiaomi_battery_desc
        ),
      badgeText = stringResource(batteryBadgeRes),
      badgeLed = batteryLed,
      buttonTag = "xiaomi_battery_button",
      onOpen = { onOpenSettings(SystemSettingsTarget.XIAOMI_BATTERY_SAVER) },
    )

    TactileDivider(modifier = Modifier.padding(vertical = 8.dp))

    // 3. Notifications & Lock Screen (auto-checked via NotificationManagerCompat + channel)
    ChecklistStepRow(
      title = stringResource(R.string.settings_xiaomi_notif_title),
      description = stringResource(R.string.settings_xiaomi_notif_desc),
      badgeText =
        stringResource(
          if (setupStatus.notificationsEnabled) R.string.settings_xiaomi_badge_enabled
          else R.string.settings_xiaomi_badge_disabled
        ),
      badgeLed = notifLed,
      buttonTag = "xiaomi_notif_button",
      onOpen = { onOpenSettings(SystemSettingsTarget.APP_NOTIFICATIONS) },
    )

    TactileDivider(modifier = Modifier.padding(vertical = 8.dp))

    // 4. System TTS Engine (auto-checked + rebinds on return from TTS settings)
    val ttsBadgeRes =
      when (setupStatus.ttsAvailability) {
        TtsAvailability.AVAILABLE -> R.string.settings_xiaomi_badge_ready
        TtsAvailability.CHECKING -> R.string.settings_xiaomi_badge_checking
        TtsAvailability.MISSING_DATA, TtsAvailability.UNAVAILABLE -> R.string.settings_xiaomi_badge_missing
      }
    ChecklistStepRow(
      title = stringResource(R.string.settings_xiaomi_tts_title),
      description = stringResource(R.string.settings_xiaomi_tts_desc),
      badgeText = stringResource(ttsBadgeRes),
      badgeLed = ttsLed,
      buttonTag = "xiaomi_tts_button",
      onOpen = { onOpenSettings(SystemSettingsTarget.TTS_ENGINE) },
    )

    Spacer(modifier = Modifier.height(12.dp))

    // 5. Lock in Recents (unverifiable -> manual checkbox inside recessed well)
    TactileWell(softFill = true, cornerRadius = 9.dp, contentPadding = PaddingValues(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = stringResource(R.string.settings_xiaomi_recents_title),
            style = MaterialTheme.typography.titleMedium,
            color = t.inkPrimary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          TactileBadge(
            text =
              stringResource(
                if (setupStatus.recentsConfirmed) R.string.settings_xiaomi_badge_confirmed
                else R.string.settings_xiaomi_badge_manual
              ),
            ledColor = recentsLed,
          )
          Spacer(modifier = Modifier.height(5.dp))
          Text(
            text = stringResource(R.string.settings_xiaomi_recents_desc),
            style = MaterialTheme.typography.bodySmall,
            color = t.inkSecondary,
          )
        }
        TactileCheckbox(
          checked = setupStatus.recentsConfirmed,
          onCheckedChange = onToggleRecentsConfirmed,
          contentDescription = stringResource(R.string.settings_xiaomi_recents_check_cd),
          modifier = Modifier.testTag("checkbox_xiaomi_recents"),
        )
      }
    }
  }
}

@Composable
private fun ChecklistStepRow(
  title: String,
  description: String,
  badgeText: String,
  badgeLed: Color,
  buttonTag: String,
  onOpen: () -> Unit,
  manualCheckbox: (@Composable () -> Unit)? = null,
) {
  val t = VoltChimeTheme.tactile
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleMedium, color = t.inkPrimary)
      Spacer(modifier = Modifier.height(4.dp))
      TactileBadge(text = badgeText, ledColor = badgeLed)
      Spacer(modifier = Modifier.height(4.dp))
      Text(text = description, style = MaterialTheme.typography.bodySmall, color = t.inkMuted)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
      if (manualCheckbox != null) {
        manualCheckbox()
        Spacer(modifier = Modifier.width(2.dp))
      }
      TactileButton(
        text = stringResource(R.string.settings_open),
        onClick = onOpen,
        compact = true,
        modifier = Modifier.width(78.dp).testTag(buttonTag),
      )
    }
  }
}
