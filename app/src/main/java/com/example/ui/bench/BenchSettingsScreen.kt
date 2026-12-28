package com.example.ui.bench

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.AudioChannel
import com.example.domain.GITHUB_REPO_URL
import com.example.domain.ThemeMode
import com.example.domain.UiSkin
import com.example.platform.SystemSettingsTarget
import com.example.ui.components.TactileFormatters
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.viewmodel.VoltChimeUiState

@Composable
fun BenchSettingsScreen(
  state: VoltChimeUiState,
  sound: BenchSoundPlayer,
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
  val c = BenchTheme.colors
  val settings = state.settings
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "language_plate") {
      BenchPlate(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        BenchSilkHeader(title = stringResource(R.string.settings_language_title), trailing = "LC-3")
        BenchInterlockRow(
          options = AppLanguage.entries.map { it to it.nativeLabel },
          selected = settings.appLanguage,
          onSelect = { lang ->
            sound.latch()
            onSelectLanguage(lang)
          },
          modifier = Modifier.testTag("app_language_segmented"),
        )
      }
    }

    item(key = "appearance_plate") {
      BenchPlate(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        BenchSilkHeader(title = stringResource(R.string.settings_theme_title), trailing = "FINISH")
        BenchInterlockRow(
          options =
            listOf(
              ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
              ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
              ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
            ),
          selected = settings.themeMode,
          onSelect = { mode ->
            sound.latch()
            onSelectThemeMode(mode)
          },
          modifier = Modifier.testTag("theme_mode_segmented"),
        )
      }
    }

    item(key = "skin_plate") {
      BenchPlate(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        BenchSilkHeader(title = stringResource(R.string.settings_skin_title), trailing = "SK-1")
        Text(
          text = stringResource(R.string.settings_skin_desc),
          style = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 11.5.sp, lineHeight = 16.sp),
          color = c.silkMuted,
        )
        Spacer(modifier = Modifier.height(8.dp))
        BenchInterlockRow(
          options =
            listOf(
              UiSkin.TACTILE to stringResource(R.string.settings_skin_tactile),
              UiSkin.BENCH_CONSOLE to stringResource(R.string.settings_skin_bench),
            ),
          selected = settings.uiSkin,
          onSelect = { skin ->
            sound.latch()
            onSelectSkin(skin)
          },
          modifier = Modifier.testTag("ui_skin_segmented"),
        )
      }
    }

    item(key = "audio_startup_plate") {
      BenchPlate(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        BenchSilkHeader(title = stringResource(R.string.settings_audio_title), trailing = "BANK B")
        BenchSwitchLine(
          title = stringResource(R.string.settings_mute_dnd_title),
          checked = settings.muteInSilentOrDnd,
          testTag = "switch_mute_dnd",
          onCheckedChange = { v ->
            sound.switchClack(v)
            onToggleMuteDnd(v)
          },
        )
        BenchGroove(modifier = Modifier.padding(vertical = 8.dp))
        BenchSwitchLine(
          title = stringResource(R.string.settings_boot_title),
          checked = settings.autoStartOnBoot,
          testTag = "switch_auto_boot",
          onCheckedChange = { v ->
            sound.switchClack(v)
            onToggleAutoStart(v)
          },
        )
        BenchGroove(modifier = Modifier.padding(vertical = 8.dp))
        BenchFieldLabel(text = stringResource(R.string.settings_channel_label).uppercase())
        Spacer(modifier = Modifier.height(6.dp))
        BenchInterlockRow(
          options =
            listOf(
              AudioChannel.MEDIA to stringResource(R.string.settings_channel_media),
              AudioChannel.NOTIFICATION to stringResource(R.string.settings_channel_notification),
            ),
          selected = settings.audioChannel,
          onSelect = { channel ->
            sound.latch()
            onSelectAudioChannel(channel)
          },
          modifier = Modifier.testTag("audio_channel_segmented"),
        )
      }
    }

    item(key = "guard_plate") {
      BenchPlate(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        BenchSilkHeader(title = stringResource(R.string.settings_guard_title), trailing = "BANK G")
        val guards =
          listOf(
            GuardSpec(
              num = "01",
              title = stringResource(R.string.settings_guard_locked_title),
              checked = settings.announceOnlyWhenLocked,
              testTag = "switch_announce_only_locked",
              onChange = onToggleAnnounceOnlyWhenLocked,
            ),
            GuardSpec(
              num = "02",
              title = stringResource(R.string.settings_guard_media_title),
              checked = settings.suppressDuringMedia,
              testTag = "switch_suppress_media",
              onChange = onToggleSuppressMedia,
            ),
            GuardSpec(
              num = "03",
              title = stringResource(R.string.settings_guard_calls_title),
              checked = settings.suppressDuringCalls,
              testTag = "switch_suppress_calls",
              onChange = onToggleSuppressCalls,
            ),
            GuardSpec(
              num = "04",
              title = stringResource(R.string.settings_guard_alarms_title),
              checked = settings.suppressDuringAlarms,
              testTag = "switch_suppress_alarms",
              onChange = onToggleSuppressAlarms,
            ),
            GuardSpec(
              num = "05",
              title = stringResource(R.string.settings_guard_assistant_title),
              checked = settings.suppressDuringAssistant,
              testTag = "switch_suppress_assistant",
              onChange = onToggleSuppressAssistant,
            ),
            GuardSpec(
              num = "06",
              title = stringResource(R.string.settings_guard_notif_title),
              checked = settings.delayDuringNotification,
              testTag = "switch_delay_notifications",
              onChange = onToggleDelayNotifications,
            ),
          )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val columns = if (maxWidth >= 460.dp) 3 else 2
          Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            guards.chunked(columns).forEach { rowItems ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
              ) {
                rowItems.forEach { spec ->
                  GuardCell(
                    spec = spec,
                    sound = sound,
                    modifier = Modifier.weight(1f),
                  )
                }
                repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
              }
            }
          }
        }
      }
    }

    if (state.isXiaomiDevice) {
      item(key = "xiaomi_plate") {
        BenchXiaomiPlate(
          state = state,
          sound = sound,
          onOpenSettings = onOpenSettings,
          onToggleAutostartConfirmed = onToggleAutostartConfirmed,
          onToggleRecentsConfirmed = onToggleRecentsConfirmed,
        )
      }
    }

    item(key = "serial_plate") {
      BenchSerialPlate(
        state = state,
        sound = sound,
        onRequestNotificationPermission = onRequestNotificationPermission,
        onOpenGithubRepo = onOpenGithubRepo,
        onCopyGithubRepoUrl = onCopyGithubRepoUrl,
      )
    }
  }
}

private data class GuardSpec(
  val num: String,
  val title: String,
  val checked: Boolean,
  val testTag: String,
  val onChange: (Boolean) -> Unit,
)

@Composable
private fun GuardCell(spec: GuardSpec, sound: BenchSoundPlayer, modifier: Modifier = Modifier) {
  val c = BenchTheme.colors
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(7.dp))
        .background(Brush.verticalGradient(listOf(Color(0x33000000), Color(0x04FFFFFF))))
        .border(1.dp, c.plateBorder.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
        .padding(horizontal = 6.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = spec.num,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.8.sp,
          ),
        color = c.silkDim,
      )
      Text(
        text = spec.title,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = 14.sp,
          ),
        color = c.silk,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
    BenchBatSwitch(
      checked = spec.checked,
      onCheckedChange = { v ->
        sound.switchClack(v)
        spec.onChange(v)
      },
      modifier = Modifier.testTag(spec.testTag),
    )
  }
}

@Composable
private fun BenchSwitchLine(
  title: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    BenchLabel(text = title, sizeSp = 13.5f, maxLines = 2, modifier = Modifier.weight(1f).padding(end = 10.dp))
    BenchBatSwitch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
