package com.example.ui.bench

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.BatteryOptimizationStatus
import com.example.domain.TtsAvailability
import com.example.platform.SystemSettingsTarget
import com.example.ui.components.TactileFormatters
import com.example.ui.theme.SpaceGroteskFamily
import com.example.viewmodel.VoltChimeUiState

@Composable
fun BenchXiaomiPlate(
  state: VoltChimeUiState,
  sound: BenchSoundPlayer,
  onOpenSettings: (SystemSettingsTarget) -> Unit,
  onToggleAutostartConfirmed: (Boolean) -> Unit,
  onToggleRecentsConfirmed: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  val status = state.setupStatus
  val isXiaomi = state.isXiaomiDevice
  val autostartLed = if (status.autostartConfirmed) c.ledEmerald else c.ledOff
  val batteryLed =
    when (status.batteryOptimization) {
      BatteryOptimizationStatus.UNRESTRICTED -> c.ledEmerald
      BatteryOptimizationStatus.OPTIMIZED -> c.ledAmber
      BatteryOptimizationStatus.RESTRICTED -> c.ledRed
    }
  val notifLed = if (status.notificationsEnabled) c.ledEmerald else c.ledAmber
  val ttsLed =
    when (status.ttsAvailability) {
      TtsAvailability.AVAILABLE -> c.ledEmerald
      TtsAvailability.CHECKING -> c.ledOff
      TtsAvailability.MISSING_DATA, TtsAvailability.UNAVAILABLE -> c.ledAmber
    }
  val recentsLed = if (status.recentsConfirmed) c.ledEmerald else c.ledOff

  val batteryBadgeRes =
    when (status.batteryOptimization) {
      BatteryOptimizationStatus.UNRESTRICTED -> R.string.settings_xiaomi_badge_unrestricted
      BatteryOptimizationStatus.OPTIMIZED -> R.string.settings_xiaomi_badge_optimized
      BatteryOptimizationStatus.RESTRICTED -> R.string.settings_xiaomi_badge_restricted
    }
  val ttsBadgeRes =
    when (status.ttsAvailability) {
      TtsAvailability.AVAILABLE -> R.string.settings_xiaomi_badge_ready
      TtsAvailability.CHECKING -> R.string.settings_xiaomi_badge_checking
      TtsAvailability.MISSING_DATA, TtsAvailability.UNAVAILABLE -> R.string.settings_xiaomi_badge_missing
    }

  BenchPlate(
    modifier = modifier.testTag("xiaomi_setup_panel"),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
  ) {
    BenchSilkHeader(
      title = stringResource(R.string.settings_xiaomi_title),
      trailingContent = {
        BenchTag(
          text =
            stringResource(
              when {
                status.isCoreSetupComplete -> R.string.settings_xiaomi_status_complete
                isXiaomi -> R.string.settings_xiaomi_detected
                else -> R.string.settings_xiaomi_generic
              }
            ),
          ledColor =
            when {
              status.isCoreSetupComplete -> c.ledEmerald
              isXiaomi -> c.ledAmber
              else -> null
            },
        )
      },
    )
    Text(
      text = stringResource(R.string.settings_xiaomi_desc),
      style = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 11.5.sp, lineHeight = 16.sp),
      color = c.silkMuted,
    )
    Spacer(modifier = Modifier.height(8.dp))
    BenchWell(cornerRadius = 7.dp, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
      Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(autostartLed, batteryLed, notifLed, ttsLed, recentsLed).forEach { color ->
              BenchLed(color = color, lit = color != c.ledOff, size = 7.dp)
            }
          }
          BenchTag(
            text =
              stringResource(
                R.string.settings_xiaomi_summary_counts,
                status.verifiedAutoCount,
                status.confirmedManualCount,
              )
          )
        }
        status.lastCheckedAtMs?.let { ts ->
          Text(
            text = stringResource(R.string.settings_xiaomi_last_checked, TactileFormatters.formatClock(ts)),
            style = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 10.sp),
            color = c.silkMuted,
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(8.dp))

    XiaomiStep(
      title = stringResource(R.string.settings_xiaomi_autostart_title),
      description = stringResource(R.string.settings_xiaomi_autostart_desc),
      badgeText =
        stringResource(
          if (status.autostartConfirmed) R.string.settings_xiaomi_badge_confirmed
          else R.string.settings_xiaomi_badge_manual
        ),
      badgeLed = autostartLed,
      buttonTag = "xiaomi_autostart_button",
      onOpen = {
        sound.keyClick()
        onOpenSettings(SystemSettingsTarget.XIAOMI_AUTOSTART)
      },
      trailing = {
        BenchCheckbox(
          checked = status.autostartConfirmed,
          contentDescription = stringResource(R.string.settings_xiaomi_autostart_check_cd),
          onCheckedChange = { v ->
            sound.switchClack(v)
            onToggleAutostartConfirmed(v)
          },
          modifier = Modifier.testTag("checkbox_xiaomi_autostart"),
        )
      },
    )
    BenchGroove(modifier = Modifier.padding(vertical = 7.dp))
    XiaomiStep(
      title = stringResource(R.string.settings_xiaomi_battery_title),
      description =
        stringResource(
          if (isXiaomi) R.string.settings_xiaomi_battery_desc_hyperos
          else R.string.settings_xiaomi_battery_desc
        ),
      badgeText = stringResource(batteryBadgeRes),
      badgeLed = batteryLed,
      buttonTag = "xiaomi_battery_button",
      onOpen = {
        sound.keyClick()
        onOpenSettings(SystemSettingsTarget.XIAOMI_BATTERY_SAVER)
      },
    )
    BenchGroove(modifier = Modifier.padding(vertical = 7.dp))
    XiaomiStep(
      title = stringResource(R.string.settings_xiaomi_notif_title),
      description = stringResource(R.string.settings_xiaomi_notif_desc),
      badgeText =
        stringResource(
          if (status.notificationsEnabled) R.string.settings_xiaomi_badge_enabled
          else R.string.settings_xiaomi_badge_disabled
        ),
      badgeLed = notifLed,
      buttonTag = "xiaomi_notif_button",
      onOpen = {
        sound.keyClick()
        onOpenSettings(SystemSettingsTarget.APP_NOTIFICATIONS)
      },
    )
    BenchGroove(modifier = Modifier.padding(vertical = 7.dp))
    XiaomiStep(
      title = stringResource(R.string.settings_xiaomi_tts_title),
      description = stringResource(R.string.settings_xiaomi_tts_desc),
      badgeText = stringResource(ttsBadgeRes),
      badgeLed = ttsLed,
      buttonTag = "xiaomi_tts_button",
      onOpen = {
        sound.keyClick()
        onOpenSettings(SystemSettingsTarget.TTS_ENGINE)
      },
    )
    BenchGroove(modifier = Modifier.padding(vertical = 7.dp))
    XiaomiStep(
      title = stringResource(R.string.settings_xiaomi_recents_title),
      description = stringResource(R.string.settings_xiaomi_recents_desc),
      badgeText =
        stringResource(
          if (status.recentsConfirmed) R.string.settings_xiaomi_badge_confirmed
          else R.string.settings_xiaomi_badge_manual
        ),
      badgeLed = recentsLed,
      trailing = {
        BenchCheckbox(
          checked = status.recentsConfirmed,
          contentDescription = stringResource(R.string.settings_xiaomi_recents_check_cd),
          onCheckedChange = { v ->
            sound.switchClack(v)
            onToggleRecentsConfirmed(v)
          },
          modifier = Modifier.testTag("checkbox_xiaomi_recents"),
        )
      },
    )
  }
}

@Composable
private fun XiaomiStep(
  title: String,
  description: String,
  badgeText: String,
  badgeLed: Color,
  buttonTag: String? = null,
  onOpen: (() -> Unit)? = null,
  trailing: (@Composable () -> Unit)? = null,
) {
  val c = BenchTheme.colors
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      BenchLabel(text = title, sizeSp = 13f, maxLines = 2)
      Spacer(modifier = Modifier.height(3.dp))
      BenchTag(text = badgeText, ledColor = if (badgeLed != c.ledOff) badgeLed else null)
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = description,
        style = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 11.sp, lineHeight = 15.sp),
        color = c.silkMuted,
      )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
      if (trailing != null) {
        trailing()
        Spacer(modifier = Modifier.width(4.dp))
      }
      if (onOpen != null && buttonTag != null) {
        BenchKeycapButton(
          text = stringResource(R.string.settings_open).uppercase(),
          onClick = onOpen,
          compact = true,
          modifier = Modifier.width(74.dp).testTag(buttonTag),
        )
      }
    }
  }
}

@Composable
private fun BenchCheckbox(
  checked: Boolean,
  contentDescription: String,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  val shape = RoundedCornerShape(6.dp)
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(28.dp)
        .clip(shape)
        .background(if (checked) c.ledEmerald else c.wellBg)
        .border(1.2.dp, if (checked) c.ledEmerald else c.silkDim, shape)
        .clickable(role = Role.Checkbox) { onCheckedChange(!checked) },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.Filled.Check,
      contentDescription = contentDescription,
      tint = if (checked) Color(0xFF0B1F12) else Color.Transparent,
      modifier = Modifier.size(18.dp),
    )
  }
}
