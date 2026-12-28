package com.example.ui.bench

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AppTab
import com.example.domain.OutputMode
import com.example.domain.ThemeMode
import com.example.platform.SystemSettingsTarget
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.viewmodel.VoltChimeUiState
import com.example.viewmodel.VoltChimeViewModel
import java.util.Locale

private data class BenchTabSpec(
  val tab: AppTab,
  val fnCode: String,
  val labelRes: Int,
  val icon: ImageVector,
  val tag: String,
)

private val BENCH_TABS =
  listOf(
    BenchTabSpec(AppTab.MONITOR, "F1", R.string.nav_monitor, Icons.Filled.Bolt, "tab_monitor"),
    BenchTabSpec(AppTab.VOICES, "F2", R.string.nav_voices, Icons.Filled.GraphicEq, "tab_voices"),
    BenchTabSpec(AppTab.SETTINGS, "F3", R.string.nav_settings, Icons.Filled.Tune, "tab_settings"),
  )

/**
 * Optional VC-800 Bench Console skin. Everything visual and sonic comes from the V1 concept
 * demo, except voice-pack on/off which uses the V2 cam-latch clunk and expand/collapse which
 * keeps the shared relay latch (identical in V1 and V2).
 */
@Composable
fun BenchRoot(
  state: VoltChimeUiState,
  viewModel: VoltChimeViewModel,
  snackbarHostState: SnackbarHostState,
  onLaunchAudioPicker: () -> Unit,
  onLaunchZipPicker: () -> Unit,
  onLaunchTemplateExport: () -> Unit,
) {
  val darkTheme =
    when (state.settings.themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }
  val colors = if (darkTheme) DarkBenchColors else LightBenchColors
  val sound = remember { BenchSoundPlayer() }
  DisposableEffect(sound) {
    onDispose { sound.release() }
  }

  BackHandler(enabled = state.selectedTab != AppTab.MONITOR) {
    viewModel.selectTab(AppTab.MONITOR)
  }

  CompositionLocalProvider(LocalBenchColors provides colors) {
    BenchChassisBackground {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        Column(modifier = Modifier.fillMaxSize()) {
          BenchHeader(
            selectedTab = state.selectedTab,
            serviceRunning = state.battery.serviceRunning && state.settings.monitoringEnabled,
            isPaused = state.settings.paused,
            sound = sound,
            onSelectTab = viewModel::selectTab,
          )
          Box(
            modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
          ) {
            BenchTabContent(
              state = state,
              viewModel = viewModel,
              sound = sound,
              onLaunchAudioPicker = onLaunchAudioPicker,
              onLaunchZipPicker = onLaunchZipPicker,
              modifier = Modifier.fillMaxHeight().widthIn(max = if (wide) 760.dp else 640.dp),
            )
          }
        }

        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp),
        ) { data ->
          BenchSnackbar(message = data.visuals.message)
        }
      }
    }

    if (state.showFormatGuide) {
      BenchFormatGuideDialog(
        sound = sound,
        onExportTemplate = onLaunchTemplateExport,
        onDismiss = { viewModel.setShowFormatGuide(false) },
      )
    }

    state.pendingDeletePack?.let { pack ->
      BenchDeletePackDialog(
        pack = pack,
        sound = sound,
        onConfirm = viewModel::confirmDeletePack,
        onDismiss = viewModel::cancelDeletePack,
      )
    }

    state.editingTakePack?.let { pack ->
      BenchTakeEditorDialog(
        pack = pack,
        disabledTakesByLevel = state.settings.disabledVoiceTakes[pack.id].orEmpty(),
        activePlayback = state.activeVoicePlayback,
        sound = sound,
        onToggleTakePreview = { level, takeId ->
          viewModel.toggleVoiceTakePreview(pack.id, level, takeId)
        },
        onToggleTake = { level, takeId, enabled ->
          viewModel.setVoiceTakeEnabled(pack.id, level, takeId, enabled)
        },
        onDismiss = viewModel::closeTakeEditor,
      )
    }
  }
}

@Composable
private fun BenchHeader(
  selectedTab: AppTab,
  serviceRunning: Boolean,
  isPaused: Boolean,
  sound: BenchSoundPlayer,
  onSelectTab: (AppTab) -> Unit,
) {
  val c = BenchTheme.colors
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .background(Brush.verticalGradient(listOf(c.chassisHi, c.chassisMid)))
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 9.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Nameplate
      Row(
        modifier =
          Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(c.wellBg)
            .border(1.dp, c.plateBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.Bolt,
          contentDescription = null,
          tint = c.accent,
          modifier = Modifier.size(17.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
          Text(
            text = stringResource(R.string.app_name).uppercase(Locale.ROOT),
            style =
              TextStyle(
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                lineHeight = 17.sp,
                letterSpacing = 1.8.sp,
              ),
            color = c.silkStrong,
            maxLines = 1,
          )
          Text(
            text = "VC-800 · " + stringResource(R.string.app_subtitle),
            style =
              TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 7.sp,
                lineHeight = 9.sp,
                letterSpacing = 0.9.sp,
              ),
            color = c.silkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Spacer(modifier = Modifier.weight(1f))
      HeaderLamp(
        label = "MONITOR",
        ledColor = c.ledEmerald,
        lit = serviceRunning,
      )
      Spacer(modifier = Modifier.width(12.dp))
      HeaderLamp(
        label = "HOLD",
        ledColor = c.ledAmber,
        lit = isPaused,
      )
    }
    Spacer(modifier = Modifier.height(9.dp))
    // F1 / F2 / F3 interlock function keys
    BenchWell(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 8.dp,
      contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        BENCH_TABS.forEach { spec ->
          val selected = spec.tab == selectedTab
          val shape = RoundedCornerShape(6.dp)
          Column(
            modifier =
              Modifier.weight(1f)
                .testTag(spec.tag)
                .clip(shape)
                .background(
                  if (selected) Brush.verticalGradient(listOf(c.keyTop, c.keyBot))
                  else Brush.verticalGradient(listOf(c.keyMid, c.keyBot.copy(alpha = 0.85f)))
                )
                .border(1.dp, if (selected) c.keyBorder else c.plateBorder.copy(alpha = 0.6f), shape)
                .clickable(role = Role.Tab) {
                  sound.latch()
                  onSelectTab(spec.tab)
                }
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = spec.fnCode,
              style =
                TextStyle(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 7.5.sp,
                  letterSpacing = 0.8.sp,
                ),
              color = c.silkDim,
              maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = spec.icon,
                contentDescription = null,
                tint = if (selected) c.accentHi else c.silkMuted,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = stringResource(spec.labelRes).uppercase(Locale.ROOT),
                style =
                  TextStyle(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.5.sp,
                  ),
                color = if (selected) c.silkStrong else c.silkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
              modifier =
                Modifier.width(if (selected) 18.dp else 6.dp)
                  .height(2.5.dp)
                  .clip(RoundedCornerShape(2.dp))
                  .background(if (selected) c.accent else c.silkDim.copy(alpha = 0.35f))
            )
          }
        }
      }
    }
    Spacer(modifier = Modifier.height(9.dp))
    BenchGroove()
  }
}

@Composable
private fun HeaderLamp(label: String, ledColor: Color, lit: Boolean) {
  val c = BenchTheme.colors
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    BenchLed(color = ledColor, lit = lit, size = 10.dp)
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = label,
      style =
        TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 7.5.sp,
          letterSpacing = 0.9.sp,
        ),
      color = c.silkMuted,
      maxLines = 1,
    )
  }
}

@Composable
private fun BenchTabContent(
  state: VoltChimeUiState,
  viewModel: VoltChimeViewModel,
  sound: BenchSoundPlayer,
  onLaunchAudioPicker: () -> Unit,
  onLaunchZipPicker: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedContent(
    targetState = state.selectedTab,
    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
    modifier = modifier.fillMaxWidth(),
    label = "bench_tab",
  ) { tab ->
    when (tab) {
      AppTab.MONITOR ->
        BenchMonitorScreen(
          state = state,
          sound = sound,
          onToggleMonitoring = viewModel::setMonitoringEnabled,
          onToggleDischarging = viewModel::setAnnounceDischarging,
          onToggleCharging = viewModel::setAnnounceCharging,
          onSelectInterval = viewModel::setAnnouncementInterval,
          onPreviewStep = { step -> viewModel.previewAnnouncement(step) },
          onTogglePaused = viewModel::setPaused,
          onOpenXiaomiGuide = { viewModel.selectTab(AppTab.SETTINGS) },
          onDismissXiaomiBanner = viewModel::dismissXiaomiBanner,
        )
      AppTab.VOICES ->
        BenchVoicesScreen(
          state = state,
          sound = sound,
          onSelectMode = viewModel::setOutputMode,
          onSelectTtsLanguage = viewModel::setTtsLanguage,
          onChangeSpeechRate = viewModel::setTtsSpeechRate,
          onChangePitch = viewModel::setTtsPitch,
          onResetTtsTone = viewModel::resetTtsTone,
          onOpenTtsSettings = { viewModel.openSystemSettings(SystemSettingsTarget.TTS_ENGINE) },
          onPreviewTts = { viewModel.previewAnnouncement(80, overrideMode = OutputMode.TTS) },
          onPickAudioFile = onLaunchAudioPicker,
          onPreviewAudioFile = {
            viewModel.previewAnnouncement(80, overrideMode = OutputMode.AUDIO_FILE)
          },
          onResetAudioFile = viewModel::resetCustomAudio,
          onImportVoicePack = onLaunchZipPicker,
          onOpenFormatGuide = { viewModel.setShowFormatGuide(true) },
          onSetPackEnabled = viewModel::setVoicePackEnabled,
          onTogglePackExpanded = viewModel::togglePackExpanded,
          onPreviewPackStep = viewModel::previewVoicePackStep,
          onSelectSoloTake = viewModel::selectSoloTake,
          onToggleWholeTake = viewModel::setWholeVoiceTakeEnabled,
          onRequestDeletePack = viewModel::requestDeletePack,
          onOpenTakeEditor = viewModel::openTakeEditor,
        )
      AppTab.SETTINGS ->
        BenchSettingsScreen(
          state = state,
          sound = sound,
          onSelectLanguage = viewModel::setAppLanguage,
          onSelectThemeMode = viewModel::setThemeMode,
          onSelectSkin = viewModel::setUiSkin,
          onToggleMuteDnd = viewModel::setMuteInSilentOrDnd,
          onToggleAutoStart = viewModel::setAutoStartOnBoot,
          onSelectAudioChannel = viewModel::setAudioChannel,
          onToggleAnnounceOnlyWhenLocked = viewModel::setAnnounceOnlyWhenLocked,
          onToggleSuppressMedia = viewModel::setSuppressDuringMedia,
          onToggleSuppressCalls = viewModel::setSuppressDuringCalls,
          onToggleSuppressAlarms = viewModel::setSuppressDuringAlarms,
          onToggleSuppressAssistant = viewModel::setSuppressDuringAssistant,
          onToggleDelayNotifications = viewModel::setDelayDuringNotification,
          onOpenSettings = viewModel::openSystemSettings,
          onToggleAutostartConfirmed = viewModel::setXiaomiAutostartConfirmed,
          onToggleRecentsConfirmed = viewModel::setXiaomiRecentsConfirmed,
          onRequestNotificationPermission = viewModel::requestNotificationPermissionExplicitly,
          onOpenGithubRepo = viewModel::openGithubRepo,
          onCopyGithubRepoUrl = viewModel::copyGithubRepoUrl,
        )
    }
  }
}

@Composable
private fun BenchSnackbar(message: String) {
  val c = BenchTheme.colors
  val shape = RoundedCornerShape(8.dp)
  Box(
    modifier =
      Modifier.widthIn(max = 520.dp)
        .fillMaxWidth()
        .clip(shape)
        .background(Brush.verticalGradient(listOf(c.wellHi, c.wellBg)))
        .border(1.dp, c.plateBorder, shape)
        .padding(horizontal = 14.dp, vertical = 10.dp)
  ) {
    Text(
      text = message,
      style = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 13.sp, lineHeight = 18.sp),
      color = c.silkStrong,
    )
  }
}
