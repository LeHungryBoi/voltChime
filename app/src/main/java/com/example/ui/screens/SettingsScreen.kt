package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.AudioChannel
import com.example.domain.ThemeMode
import com.example.platform.SystemSettingsTarget
import com.example.ui.components.TactileBadge
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileButtonVariant
import com.example.ui.components.TactileDivider
import com.example.ui.components.TactileFormatters
import com.example.ui.components.TactilePanel
import com.example.ui.components.TactileSectionHeader
import com.example.ui.components.TactileSegmentedControl
import com.example.ui.components.TactileSettingRow
import com.example.ui.components.TactileSwitch
import com.example.ui.components.TactileWell
import com.example.ui.theme.VoltChimeTheme
import com.example.viewmodel.VoltChimeUiState

@Composable
fun SettingsScreen(
  state: VoltChimeUiState,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onToggleMuteDnd: (Boolean) -> Unit,
  onToggleAutoStart: (Boolean) -> Unit,
  onSelectAudioChannel: (AudioChannel) -> Unit,
  onOpenSettings: (SystemSettingsTarget) -> Unit,
  onRequestNotificationPermission: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  val settings = state.settings

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item(key = "language_panel") {
      TactilePanel(contentPadding = PaddingValues(16.dp)) {
        TactileSectionHeader(title = stringResource(R.string.settings_language_title))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.settings_language_desc),
          style = MaterialTheme.typography.bodySmall,
          color = t.inkMuted,
        )
        Spacer(modifier = Modifier.height(10.dp))
        TactileSegmentedControl(
          options = AppLanguage.entries.map { it to it.nativeLabel },
          selected = settings.appLanguage,
          onSelect = onSelectLanguage,
          modifier = Modifier.testTag("app_language_segmented"),
        )
      }
    }

    item(key = "theme_panel") {
      TactilePanel(contentPadding = PaddingValues(16.dp)) {
        TactileSectionHeader(title = stringResource(R.string.settings_theme_title))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.settings_theme_desc),
          style = MaterialTheme.typography.bodySmall,
          color = t.inkMuted,
        )
        Spacer(modifier = Modifier.height(10.dp))
        TactileSegmentedControl(
          options =
            listOf(
              ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
              ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
              ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
            ),
          selected = settings.themeMode,
          onSelect = onSelectThemeMode,
          modifier = Modifier.testTag("theme_mode_segmented"),
        )
      }
    }

    item(key = "audio_startup_panel") {
      TactilePanel(contentPadding = PaddingValues(16.dp)) {
        TactileSectionHeader(title = stringResource(R.string.settings_audio_title))
        Spacer(modifier = Modifier.height(10.dp))

        TactileSettingRow(
          title = stringResource(R.string.settings_mute_dnd_title),
          description = stringResource(R.string.settings_mute_dnd_desc),
          trailing = {
            TactileSwitch(
              checked = settings.muteInSilentOrDnd,
              onCheckedChange = onToggleMuteDnd,
              modifier = Modifier.testTag("switch_mute_dnd"),
            )
          },
        )

        TactileDivider(modifier = Modifier.padding(vertical = 10.dp))

        TactileSettingRow(
          title = stringResource(R.string.settings_boot_title),
          description = stringResource(R.string.settings_boot_desc),
          trailing = {
            TactileSwitch(
              checked = settings.autoStartOnBoot,
              onCheckedChange = onToggleAutoStart,
              modifier = Modifier.testTag("switch_auto_boot"),
            )
          },
        )

        TactileDivider(modifier = Modifier.padding(vertical = 12.dp))

        Text(
          text = stringResource(R.string.settings_channel_label),
          style = MaterialTheme.typography.titleMedium,
          color = t.inkPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        TactileSegmentedControl(
          options =
            listOf(
              AudioChannel.MEDIA to stringResource(R.string.settings_channel_media),
              AudioChannel.NOTIFICATION to stringResource(R.string.settings_channel_notification),
            ),
          selected = settings.audioChannel,
          onSelect = onSelectAudioChannel,
          modifier = Modifier.testTag("audio_channel_segmented"),
        )
      }
    }

    item(key = "xiaomi_panel") {
      TactilePanel(
        borderColor = if (state.isXiaomiDevice) t.warningBorder else t.panelBorder,
        contentPadding = PaddingValues(16.dp),
      ) {
        TactileSectionHeader(
          title = stringResource(R.string.settings_xiaomi_title),
          ledColor = if (state.isXiaomiDevice) t.ledAmber else t.ledOff,
          trailing = {
            TactileBadge(
              text =
                stringResource(
                  if (state.isXiaomiDevice) R.string.settings_xiaomi_detected
                  else R.string.settings_xiaomi_generic
                ),
              ledColor = if (state.isXiaomiDevice) t.ledAmber else null,
              backgroundColor = if (state.isXiaomiDevice) t.warningFill else t.wellFillSoft,
              borderColor = if (state.isXiaomiDevice) t.warningBorder else t.wellBorder,
              textColor = if (state.isXiaomiDevice) t.warningInk else t.inkSecondary,
            )
          },
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.settings_xiaomi_desc),
          style = MaterialTheme.typography.bodySmall,
          color = t.inkMuted,
        )
        Spacer(modifier = Modifier.height(12.dp))

        XiaomiActionRow(
          title = stringResource(R.string.settings_xiaomi_autostart_title),
          description = stringResource(R.string.settings_xiaomi_autostart_desc),
          testTag = "xiaomi_autostart_button",
          onClick = { onOpenSettings(SystemSettingsTarget.XIAOMI_AUTOSTART) },
        )
        TactileDivider(modifier = Modifier.padding(vertical = 8.dp))
        XiaomiActionRow(
          title = stringResource(R.string.settings_xiaomi_battery_title),
          description = stringResource(R.string.settings_xiaomi_battery_desc),
          testTag = "xiaomi_battery_button",
          onClick = { onOpenSettings(SystemSettingsTarget.XIAOMI_BATTERY_SAVER) },
        )
        TactileDivider(modifier = Modifier.padding(vertical = 8.dp))
        XiaomiActionRow(
          title = stringResource(R.string.settings_xiaomi_notif_title),
          description = stringResource(R.string.settings_xiaomi_notif_desc),
          testTag = "xiaomi_notif_button",
          onClick = { onOpenSettings(SystemSettingsTarget.APP_NOTIFICATIONS) },
        )
        TactileDivider(modifier = Modifier.padding(vertical = 8.dp))
        XiaomiActionRow(
          title = stringResource(R.string.settings_xiaomi_tts_title),
          description = stringResource(R.string.settings_xiaomi_tts_desc),
          testTag = "xiaomi_tts_button",
          onClick = { onOpenSettings(SystemSettingsTarget.TTS_ENGINE) },
        )

        Spacer(modifier = Modifier.height(12.dp))
        TactileWell(softFill = true, cornerRadius = 9.dp, contentPadding = PaddingValues(12.dp)) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = stringResource(R.string.settings_xiaomi_recents_title),
              style = MaterialTheme.typography.titleMedium,
              color = t.inkPrimary,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = stringResource(R.string.settings_xiaomi_recents_desc),
              style = MaterialTheme.typography.bodySmall,
              color = t.inkSecondary,
            )
          }
        }
      }
    }

    item(key = "about_panel") {
      TactilePanel(contentPadding = PaddingValues(16.dp)) {
        TactileSectionHeader(title = stringResource(R.string.settings_about_title))
        Spacer(modifier = Modifier.height(10.dp))
        TactileWell(softFill = true, cornerRadius = 10.dp, contentPadding = PaddingValues(12.dp)) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoSpecRow(
              label = stringResource(R.string.settings_about_version),
              value = BuildConfig.VERSION_NAME,
            )
            TactileDivider()
            InfoSpecRow(
              label = stringResource(R.string.settings_about_build),
              value = "#${BuildConfig.VERSION_CODE}",
            )
            TactileDivider()
            InfoSpecRow(
              label = stringResource(R.string.settings_about_storage),
              value = TactileFormatters.formatBytes(state.totalPackStorageBytes),
            )
            TactileDivider()
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.settings_about_notif_perm),
                style = MaterialTheme.typography.bodyMedium,
                color = t.inkSecondary,
              )
              if (state.hasNotificationPermission) {
                TactileBadge(
                  text = stringResource(R.string.settings_perm_granted),
                  ledColor = t.ledEmerald,
                )
              } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  TactileBadge(
                    text = stringResource(R.string.settings_perm_needed),
                    ledColor = t.ledAmber,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  TactileButton(
                    text = stringResource(R.string.settings_perm_grant),
                    onClick = onRequestNotificationPermission,
                    variant = TactileButtonVariant.PRIMARY,
                    compact = true,
                    modifier = Modifier.width(84.dp).testTag("grant_notif_perm_button"),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun XiaomiActionRow(
  title: String,
  description: String,
  testTag: String,
  onClick: () -> Unit,
) {
  TactileSettingRow(
    title = title,
    description = description,
    trailing = {
      TactileButton(
        text = stringResource(R.string.settings_open),
        onClick = onClick,
        compact = true,
        modifier = Modifier.width(84.dp).testTag(testTag),
      )
    },
  )
}

@Composable
private fun InfoSpecRow(label: String, value: String) {
  val t = VoltChimeTheme.tactile
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium, color = t.inkSecondary)
    Text(text = value, style = MaterialTheme.typography.labelMedium, color = t.inkPrimary)
  }
}
