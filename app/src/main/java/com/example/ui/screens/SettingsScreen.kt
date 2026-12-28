package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.AudioChannel
import com.example.domain.GITHUB_REPO_URL
import com.example.domain.ThemeMode
import com.example.domain.UiSkin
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
import com.example.ui.components.XiaomiSetupPanel
import com.example.ui.theme.VoltChimeTheme
import com.example.viewmodel.VoltChimeUiState

@Composable
fun SettingsScreen(
  state: VoltChimeUiState,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onSelectSkin: (UiSkin) -> Unit,
  onToggleMuteDnd: (Boolean) -> Unit,
  onToggleAutoStart: (Boolean) -> Unit,
  onSelectAudioChannel: (AudioChannel) -> Unit,
  onToggleAnnounceOnlyWhenLocked: (Boolean) -> Unit,
  onToggleSuppressMedia: (Boolean) -> Unit,
  onToggleSuppressCalls: (Boolean) -> Unit,
  onToggleSuppressAlarms: (Boolean) -> Unit,
  onToggleSuppressAssistant: (Boolean) -> Unit,
  onToggleDelayNotifications: (Boolean) -> Unit,
  onOpenSettings: (SystemSettingsTarget) -> Unit,
  onToggleAutostartConfirmed: (Boolean) -> Unit,
  onToggleRecentsConfirmed: (Boolean) -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onOpenGithubRepo: () -> Unit,
  onCopyGithubRepoUrl: () -> Unit,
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

    item(key = "skin_panel") {
      TactilePanel(contentPadding = PaddingValues(16.dp)) {
        TactileSectionHeader(title = stringResource(R.string.settings_skin_title))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.settings_skin_desc),
          style = MaterialTheme.typography.bodySmall,
          color = t.inkMuted,
        )
        Spacer(modifier = Modifier.height(10.dp))
        TactileSegmentedControl(
          options =
            listOf(
              UiSkin.TACTILE to stringResource(R.string.settings_skin_tactile),
              UiSkin.BENCH_CONSOLE to stringResource(R.string.settings_skin_bench),
            ),
          selected = settings.uiSkin,
          onSelect = onSelectSkin,
          modifier = Modifier.testTag("ui_skin_segmented"),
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

    item(key = "audio_guard_panel") {
      TactilePanel(contentPadding = PaddingValues(16.dp)) {
        TactileSectionHeader(title = stringResource(R.string.settings_guard_title))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.settings_guard_desc),
          style = MaterialTheme.typography.bodySmall,
          color = t.inkMuted,
        )
        Spacer(modifier = Modifier.height(10.dp))

        GuardToggleRow(
          title = stringResource(R.string.settings_guard_locked_title),
          description = stringResource(R.string.settings_guard_locked_desc),
          checked = settings.announceOnlyWhenLocked,
          onCheckedChange = onToggleAnnounceOnlyWhenLocked,
          testTag = "switch_announce_only_locked",
        )
        TactileDivider(modifier = Modifier.padding(vertical = 10.dp))
        GuardToggleRow(
          title = stringResource(R.string.settings_guard_media_title),
          description = stringResource(R.string.settings_guard_media_desc),
          checked = settings.suppressDuringMedia,
          onCheckedChange = onToggleSuppressMedia,
          testTag = "switch_suppress_media",
        )
        TactileDivider(modifier = Modifier.padding(vertical = 10.dp))
        GuardToggleRow(
          title = stringResource(R.string.settings_guard_calls_title),
          description = stringResource(R.string.settings_guard_calls_desc),
          checked = settings.suppressDuringCalls,
          onCheckedChange = onToggleSuppressCalls,
          testTag = "switch_suppress_calls",
        )
        TactileDivider(modifier = Modifier.padding(vertical = 10.dp))
        GuardToggleRow(
          title = stringResource(R.string.settings_guard_alarms_title),
          description = stringResource(R.string.settings_guard_alarms_desc),
          checked = settings.suppressDuringAlarms,
          onCheckedChange = onToggleSuppressAlarms,
          testTag = "switch_suppress_alarms",
        )
        TactileDivider(modifier = Modifier.padding(vertical = 10.dp))
        GuardToggleRow(
          title = stringResource(R.string.settings_guard_assistant_title),
          description = stringResource(R.string.settings_guard_assistant_desc),
          checked = settings.suppressDuringAssistant,
          onCheckedChange = onToggleSuppressAssistant,
          testTag = "switch_suppress_assistant",
        )
        TactileDivider(modifier = Modifier.padding(vertical = 10.dp))
        GuardToggleRow(
          title = stringResource(R.string.settings_guard_notif_title),
          description = stringResource(R.string.settings_guard_notif_desc),
          checked = settings.delayDuringNotification,
          onCheckedChange = onToggleDelayNotifications,
          testTag = "switch_delay_notifications",
        )
      }
    }

    if (state.isXiaomiDevice) {
      item(key = "xiaomi_panel") {
        XiaomiSetupPanel(
          isXiaomiDevice = state.isXiaomiDevice,
          setupStatus = state.setupStatus,
          onOpenSettings = onOpenSettings,
          onToggleAutostartConfirmed = onToggleAutostartConfirmed,
          onToggleRecentsConfirmed = onToggleRecentsConfirmed,
        )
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
            TactileDivider()
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Column(
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onOpenGithubRepo)
                    .padding(horizontal = 2.dp, vertical = 4.dp)
                    .testTag("open_github_repo"),
                verticalArrangement = Arrangement.Center,
              ) {
                Text(
                  text = stringResource(R.string.settings_about_github_label),
                  style = MaterialTheme.typography.bodyMedium,
                  color = t.inkSecondary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = GITHUB_REPO_URL,
                  style = MaterialTheme.typography.labelSmall,
                  color = t.inkPrimary,
                  textDecoration = TextDecoration.Underline,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              TactileButton(
                text = stringResource(R.string.settings_about_github_copy),
                onClick = onCopyGithubRepoUrl,
                compact = true,
                modifier = Modifier.width(96.dp).testTag("copy_github_repo_url"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun GuardToggleRow(
  title: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  val t = VoltChimeTheme.tactile
  TactileSettingRow(
    title = title,
    description = description,
    trailing = {
      TactileSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        activeLedColor = t.ledAmber,
        modifier = Modifier.testTag(testTag),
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
