package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.example.domain.AppTab
import com.example.domain.OutputMode
import com.example.domain.UiSkin
import com.example.platform.SystemSettingsTarget
import com.example.ui.bench.BenchRoot
import com.example.ui.components.TactileBottomDock
import com.example.ui.components.TactileChassisBackground
import com.example.ui.components.TactileHeaderBar
import com.example.ui.components.TactileNavRail
import com.example.ui.screens.DeleteVoicePackDialog
import com.example.ui.screens.MonitorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoicePackFormatGuideDialog
import com.example.ui.screens.VoicePackTakeEditorDialog
import com.example.ui.screens.VoicesScreen
import com.example.ui.theme.VoltChimeTheme
import com.example.viewmodel.VoltChimeUiState
import com.example.viewmodel.VoltChimeViewModel

@Composable
fun VoltChimeRoot(
  state: VoltChimeUiState,
  viewModel: VoltChimeViewModel,
  snackbarHostState: SnackbarHostState,
  onLaunchAudioPicker: () -> Unit,
  onLaunchZipPicker: () -> Unit,
  onLaunchTemplateExport: () -> Unit,
) {
  if (state.settings.uiSkin == UiSkin.BENCH_CONSOLE) {
    BenchRoot(
      state = state,
      viewModel = viewModel,
      snackbarHostState = snackbarHostState,
      onLaunchAudioPicker = onLaunchAudioPicker,
      onLaunchZipPicker = onLaunchZipPicker,
      onLaunchTemplateExport = onLaunchTemplateExport,
    )
    return
  }

  BackHandler(enabled = state.selectedTab != AppTab.MONITOR) {
    viewModel.selectTab(AppTab.MONITOR)
  }

  TactileChassisBackground {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 840.dp

      if (useNavRail) {
        Row(modifier = Modifier.fillMaxSize()) {
          TactileNavRail(
            selectedTab = state.selectedTab,
            onSelectTab = viewModel::selectTab,
          )
          Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            TactileHeaderBar(
              serviceRunning = state.battery.serviceRunning,
              isPaused = state.settings.paused,
            )
            Box(
              modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(),
              contentAlignment = Alignment.TopCenter,
            ) {
              TabContent(
                state = state,
                viewModel = viewModel,
                onLaunchAudioPicker = onLaunchAudioPicker,
                onLaunchZipPicker = onLaunchZipPicker,
                modifier = Modifier.fillMaxHeight().widthIn(max = 680.dp),
              )
            }
          }
        }
      } else {
        Column(modifier = Modifier.fillMaxSize()) {
          TactileHeaderBar(
            serviceRunning = state.battery.serviceRunning,
            isPaused = state.settings.paused,
          )
          Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
          ) {
            TabContent(
              state = state,
              viewModel = viewModel,
              onLaunchAudioPicker = onLaunchAudioPicker,
              onLaunchZipPicker = onLaunchZipPicker,
              modifier = Modifier.fillMaxHeight().widthIn(max = 640.dp),
            )
          }
          TactileBottomDock(
            selectedTab = state.selectedTab,
            onSelectTab = viewModel::selectTab,
          )
        }
      }

      SnackbarHost(
        hostState = snackbarHostState,
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(
              start = 16.dp,
              end = 16.dp,
              bottom = if (useNavRail) 20.dp else 90.dp,
            ),
      ) { data ->
        TactileSnackbar(message = data.visuals.message)
      }
    }
  }

  if (state.showFormatGuide) {
    VoicePackFormatGuideDialog(
      onExportTemplate = onLaunchTemplateExport,
      onDismiss = { viewModel.setShowFormatGuide(false) },
    )
  }

  state.pendingDeletePack?.let { pack ->
    DeleteVoicePackDialog(
      pack = pack,
      onConfirm = viewModel::confirmDeletePack,
      onDismiss = viewModel::cancelDeletePack,
    )
  }

  state.editingTakePack?.let { pack ->
    VoicePackTakeEditorDialog(
      pack = pack,
      disabledTakesByLevel = state.settings.disabledVoiceTakes[pack.id].orEmpty(),
      activePlayback = state.activeVoicePlayback,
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

@Composable
private fun TabContent(
  state: VoltChimeUiState,
  viewModel: VoltChimeViewModel,
  onLaunchAudioPicker: () -> Unit,
  onLaunchZipPicker: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedContent(
    targetState = state.selectedTab,
    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
    modifier = modifier.fillMaxWidth(),
    label = "voltchime_tab",
  ) { tab ->
    when (tab) {
      AppTab.MONITOR ->
        MonitorScreen(
          state = state,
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
        VoicesScreen(
          state = state,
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
        SettingsScreen(
          state = state,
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
private fun TactileSnackbar(message: String) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(10.dp)
  Box(
    modifier =
      Modifier.widthIn(max = 520.dp)
        .fillMaxWidth()
        .shadow(8.dp, shape, false, t.panelDropShadow, t.panelDropShadow)
        .clip(shape)
        .background(t.snackbarSurface)
        .border(1.dp, t.snackbarBorder, shape)
        .padding(horizontal = 16.dp, vertical = 12.dp)
  ) {
    Text(text = message, style = MaterialTheme.typography.bodyMedium, color = t.snackbarInk)
  }
}
