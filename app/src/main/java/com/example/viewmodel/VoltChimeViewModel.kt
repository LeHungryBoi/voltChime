package com.example.viewmodel

import android.Manifest
import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.VoltChimeApp
import com.example.domain.ActiveVoicePlayback
import com.example.domain.AnnouncementEvent
import com.example.domain.AnnouncementInterval
import com.example.domain.AppLanguage
import com.example.domain.AppSettings
import com.example.domain.AppTab
import com.example.domain.AudioChannel
import com.example.domain.BatteryOptimizationStatus
import com.example.domain.BatterySnapshot
import com.example.domain.GITHUB_REPO_URL
import com.example.domain.OutputMode
import com.example.domain.ThemeMode
import com.example.domain.TtsAvailability
import com.example.domain.TtsLanguage
import com.example.domain.VoicePack
import com.example.domain.VoicePackImportError
import com.example.domain.VoicePackImportResult
import com.example.domain.XiaomiSetupStatus
import com.example.platform.BatteryReader
import com.example.platform.LocaleController
import com.example.platform.SettingsLaunchResult
import com.example.platform.SystemSettingsTarget
import com.example.platform.XiaomiCompatHelper
import com.example.service.BatteryMonitorService
import com.example.service.VoltChimeTileService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VoltChimeUiState(
  val selectedTab: AppTab = AppTab.MONITOR,
  val settings: AppSettings = AppSettings(),
  val battery: BatterySnapshot = BatterySnapshot(),
  val recentEvents: List<AnnouncementEvent> = emptyList(),
  val voicePacks: List<VoicePack> = emptyList(),
  val ttsAvailability: TtsAvailability = TtsAvailability.CHECKING,
  val isImportingPack: Boolean = false,
  val isSilentOrDnd: Boolean = false,
  val isXiaomiDevice: Boolean = XiaomiCompatHelper.isXiaomiDevice(),
  val hasNotificationPermission: Boolean = true,
  val setupStatus: XiaomiSetupStatus = XiaomiSetupStatus(),
  val expandedPackId: String? = null,
  val pendingDeletePack: VoicePack? = null,
  val showFormatGuide: Boolean = false,
  val editingTakePackId: String? = null,
  val activeVoicePlayback: ActiveVoicePlayback? = null,
  val soloTakeByPack: Map<String, String> = emptyMap(),
  val lastPlayedTakeByPack: Map<String, String> = emptyMap(),
) {
  val enabledVoicePacks: List<VoicePack>
    get() = voicePacks.filter { it.id in settings.enabledVoicePackIds }

  val editingTakePack: VoicePack?
    get() = editingTakePackId?.let { id -> voicePacks.firstOrNull { it.id == id && it.isMultiTake } }

  val totalPackStorageBytes: Long
    get() = voicePacks.filterNot { it.isBuiltIn }.sumOf { it.sizeBytes }
}

sealed interface VoltChimeUiEvent {
  data class ShowMessage(@StringRes val resId: Int, val args: List<Any> = emptyList()) :
    VoltChimeUiEvent
  data object RequestNotificationPermission : VoltChimeUiEvent
  data object RecreateForLocale : VoltChimeUiEvent
}

/**
 * Single source of truth for the VoltChime UI layer. All side effects (DataStore writes,
 * ZIP import/export, foreground service control, audio previews, and settings intents)
 * live here so Composables remain purely declarative.
 */
class VoltChimeViewModel(application: Application) : AndroidViewModel(application) {

  private val app = application as VoltChimeApp
  private val container = app.container

  private val selectedTab = MutableStateFlow(AppTab.MONITOR)
  private val isImportingPack = MutableStateFlow(false)
  private val isSilentOrDnd = MutableStateFlow(false)
  private val hasNotificationPermission = MutableStateFlow(checkNotificationPermission())
  private val expandedPackId = MutableStateFlow<String?>(null)
  private val pendingDeletePack = MutableStateFlow<VoicePack?>(null)
  private val showFormatGuide = MutableStateFlow(false)
  private val editingTakePackId = MutableStateFlow<String?>(null)
  private val soloTakeByPack = MutableStateFlow<Map<String, String>>(emptyMap())
  private val lastPlayedTakeByPack = MutableStateFlow<Map<String, String>>(emptyMap())
  private val liveSetupChecks = MutableStateFlow(readLiveSetupChecks())
  private var pendingStartAfterPermission = false
  private var pendingTtsRebind = false

  private val _events = MutableSharedFlow<VoltChimeUiEvent>(extraBufferCapacity = 8)
  val events: SharedFlow<VoltChimeUiEvent> = _events.asSharedFlow()

  private val ephemeralUi =
    combine(
      selectedTab,
      isImportingPack,
      isSilentOrDnd,
      hasNotificationPermission,
      expandedPackId,
    ) { tab, importing, silent, notifPerm, expanded ->
      EphemeralTuple(tab, importing, silent, notifPerm, expanded)
    }

  private val dialogUi =
    combine(
      pendingDeletePack,
      showFormatGuide,
      liveSetupChecks,
      editingTakePackId,
    ) { deletePack, guide, checks, editingTakes ->
      OverlayTuple(deletePack, guide, checks, editingTakes)
    }

  private val takeUi =
    combine(
      soloTakeByPack,
      lastPlayedTakeByPack,
      container.announcementCoordinator.activeVoicePlayback,
    ) { solo, last, active ->
      TakeTuple(solo, last, active)
    }

  val uiState: StateFlow<VoltChimeUiState> =
    combine(
        container.settingsRepository.settings,
        container.batteryStateBus.snapshot,
        container.batteryStateBus.recentEvents,
        container.voicePackRepository.packs,
        container.announcementCoordinator.ttsAvailability,
      ) { settings, battery, log, packs, ttsAvail ->
        CoreTuple(settings, battery, log, packs, ttsAvail)
      }
      .combine(ephemeralUi) { core, eph -> core to eph }
      .combine(dialogUi) { (core, eph), overlay -> Triple(core, eph, overlay) }
      .combine(takeUi) { (core, eph, overlay), take ->
        VoltChimeUiState(
          selectedTab = eph.tab,
          settings = core.settings,
          battery = core.battery,
          recentEvents = core.log,
          voicePacks = core.packs,
          ttsAvailability = core.ttsAvail,
          isImportingPack = eph.importing,
          isSilentOrDnd = eph.silent,
          hasNotificationPermission = eph.notifPerm,
          setupStatus =
            XiaomiSetupStatus(
              batteryOptimization = overlay.checks.batteryOptimization,
              notificationsEnabled = overlay.checks.notificationsEnabled,
              ttsAvailability = core.ttsAvail,
              autostartConfirmed = core.settings.xiaomiAutostartConfirmed,
              recentsConfirmed = core.settings.xiaomiRecentsConfirmed,
              lastCheckedAtMs = overlay.checks.checkedAtMs,
            ),
          expandedPackId = eph.expanded,
          pendingDeletePack = overlay.deletePack,
          showFormatGuide = overlay.guide,
          editingTakePackId = overlay.editingTakes,
          activeVoicePlayback = take.active,
          soloTakeByPack = take.solo,
          lastPlayedTakeByPack = take.last,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = VoltChimeUiState(hasNotificationPermission = checkNotificationPermission()),
      )

  init {
    syncAppLanguageWithPlatform()
    viewModelScope.launch { container.voicePackRepository.refresh() }
    viewModelScope.launch {
      container.announcementCoordinator.activeVoicePlayback.collect { playback ->
        val takeId = playback?.takeId ?: return@collect
        lastPlayedTakeByPack.update { it + (playback.packId to takeId) }
      }
    }
    viewModelScope.launch {
      container.settingsRepository.settings
        .map { it.ttsLanguage }
        .distinctUntilChanged()
        .collect { lang -> container.announcementCoordinator.warmUpAndCheck(lang) }
    }
    ensureMonitoringServiceRunning()
    refreshDeviceStatus()
  }

  /**
   * If the user left the monitor enabled but the foreground service is no longer alive
   * (process reclaimed, OEM battery manager, etc.), bring it back on app launch/resume so
   * the persisted "on" state never becomes a silent lie.
   */
  private fun ensureMonitoringServiceRunning() {
    viewModelScope.launch {
      val settings = container.settingsRepository.settings.first()
      if (settings.monitoringEnabled && !container.batteryStateBus.snapshot.value.serviceRunning) {
        BatteryMonitorService.start(app)
      }
    }
  }

  fun selectTab(tab: AppTab) {
    selectedTab.value = tab
    refreshDeviceStatus()
  }

  fun refreshDeviceStatus(fromResume: Boolean = false) {
    ensureMonitoringServiceRunning()
    val reading = BatteryReader.readCurrent(app)
    container.batteryStateBus.updateBattery(reading.level, reading.isCharging, reading.isFull)
    isSilentOrDnd.value = container.announcementCoordinator.isSilentOrDndActive()
    hasNotificationPermission.value = checkNotificationPermission()
    liveSetupChecks.value = readLiveSetupChecks()
    val currentLang = uiState.value.settings.ttsLanguage
    val currentTts = container.announcementCoordinator.ttsAvailability.value
    if (
      pendingTtsRebind ||
        (fromResume &&
          (currentTts == TtsAvailability.MISSING_DATA ||
            currentTts == TtsAvailability.UNAVAILABLE))
    ) {
      pendingTtsRebind = false
      container.announcementCoordinator.rebindAndCheck(currentLang)
    } else {
      container.announcementCoordinator.warmUpAndCheck(currentLang)
    }
  }

  fun setMonitoringEnabled(enabled: Boolean) {
    if (enabled) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !checkNotificationPermission()) {
        pendingStartAfterPermission = true
        _events.tryEmit(VoltChimeUiEvent.RequestNotificationPermission)
        return
      }
      startMonitoringInternal()
    } else {
      pendingStartAfterPermission = false
      viewModelScope.launch {
        container.settingsRepository.setMonitoringEnabled(false)
        BatteryMonitorService.stop(app)
        _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_monitor_stopped))
      }
    }
  }

  fun onNotificationPermissionResult(granted: Boolean) {
    hasNotificationPermission.value = granted || checkNotificationPermission()
    liveSetupChecks.value = readLiveSetupChecks()
    if (!granted) {
      _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_notif_permission_hint))
    }
    if (pendingStartAfterPermission) {
      pendingStartAfterPermission = false
      startMonitoringInternal()
    }
  }

  fun requestNotificationPermissionExplicitly() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      _events.tryEmit(VoltChimeUiEvent.RequestNotificationPermission)
    }
  }

  private fun startMonitoringInternal() {
    viewModelScope.launch {
      container.settingsRepository.setMonitoringEnabled(true)
      val started = BatteryMonitorService.start(app)
      if (started) {
        _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_monitor_started))
      } else {
        container.settingsRepository.setMonitoringEnabled(false)
        _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_monitor_start_failed))
      }
    }
  }

  fun setPaused(paused: Boolean) {
    if (paused) {
      container.announcementCoordinator.stopCurrentPlayback()
    }
    viewModelScope.launch {
      container.settingsRepository.setPaused(paused)
      VoltChimeTileService.requestTileRefresh(app)
    }
  }

  fun setAnnouncementInterval(interval: AnnouncementInterval) {
    viewModelScope.launch { container.settingsRepository.setAnnouncementInterval(interval) }
  }

  fun setAnnounceDischarging(enabled: Boolean) {
    viewModelScope.launch { container.settingsRepository.setAnnounceDischarging(enabled) }
  }

  fun setAnnounceCharging(enabled: Boolean) {
    viewModelScope.launch { container.settingsRepository.setAnnounceCharging(enabled) }
  }

  fun setOutputMode(mode: OutputMode) {
    viewModelScope.launch { container.settingsRepository.setOutputMode(mode) }
  }

  fun setTtsLanguage(language: TtsLanguage) {
    viewModelScope.launch { container.settingsRepository.setTtsLanguage(language) }
  }

  fun setTtsSpeechRate(rate: Float) {
    viewModelScope.launch { container.settingsRepository.setTtsSpeechRate(rate) }
  }

  fun setTtsPitch(pitch: Float) {
    viewModelScope.launch { container.settingsRepository.setTtsPitch(pitch) }
  }

  fun resetTtsTone() {
    viewModelScope.launch {
      container.settingsRepository.setTtsSpeechRate(1.0f)
      container.settingsRepository.setTtsPitch(1.0f)
    }
  }

  fun previewAnnouncement(
    level: Int,
    overrideMode: OutputMode? = null,
    overridePackId: String? = null,
    overrideTakeId: String? = null,
  ) {
    isSilentOrDnd.value = container.announcementCoordinator.isSilentOrDndActive()
    val state = uiState.value
    val started =
      container.announcementCoordinator.announce(
        level = level,
        isCharging = state.battery.isCharging && level == 100,
        settings = state.settings,
        isPreview = true,
        overridePackId = overridePackId,
        overrideMode = overrideMode,
        overrideTakeId = overrideTakeId,
      )
    if (!started) {
      _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_tts_not_ready))
    }
  }

  fun previewVoiceTake(packId: String, level: Int, takeId: String) {
    previewAnnouncement(
      level = level,
      overrideMode = OutputMode.VOICE_PACK,
      overridePackId = packId,
      overrideTakeId = takeId,
    )
  }

  fun previewVoicePackStep(packId: String, level: Int) {
    previewAnnouncement(
      level = level,
      overrideMode = OutputMode.VOICE_PACK,
      overridePackId = packId,
      overrideTakeId = soloTakeByPack.value[packId],
    )
  }

  fun toggleVoiceTakePreview(packId: String, level: Int, takeId: String) {
    val active = container.announcementCoordinator.activeVoicePlayback.value
    if (active != null && active.packId == packId && active.level == level && active.takeId == takeId) {
      container.announcementCoordinator.stopCurrentPlayback()
    } else {
      previewVoiceTake(packId, level, takeId)
    }
  }

  fun selectSoloTake(packId: String, takeId: String?) {
    val current = soloTakeByPack.value[packId]
    val next = if (takeId == null || takeId == current) null else takeId
    if (next == current) return
    val active = container.announcementCoordinator.activeVoicePlayback.value
    if (active?.packId == packId) {
      container.announcementCoordinator.stopCurrentPlayback()
    }
    soloTakeByPack.update { map ->
      if (next == null) map - packId else map + (packId to next)
    }
  }

  fun setVoiceTakeEnabled(packId: String, level: Int, takeId: String, enabled: Boolean) {
    if (!enabled) {
      val active = container.announcementCoordinator.activeVoicePlayback.value
      if (active?.packId == packId && active.level == level && active.takeId == takeId) {
        container.announcementCoordinator.stopCurrentPlayback()
      }
    }
    viewModelScope.launch {
      container.settingsRepository.setVoiceTakeEnabled(packId, level, takeId, enabled)
    }
  }

  fun setWholeVoiceTakeEnabled(packId: String, takeId: String, enabled: Boolean) {
    if (!enabled) {
      if (soloTakeByPack.value[packId] == takeId) {
        soloTakeByPack.update { it - packId }
      }
      val active = container.announcementCoordinator.activeVoicePlayback.value
      if (active?.packId == packId && active.takeId == takeId) {
        container.announcementCoordinator.stopCurrentPlayback()
      }
    }
    viewModelScope.launch {
      container.settingsRepository.setVoiceTakeEnabledAllLevels(packId, takeId, enabled)
    }
  }

  fun clearRecentEvents() {
    container.batteryStateBus.clearEvents()
  }

  fun dismissXiaomiBanner() {
    viewModelScope.launch { container.settingsRepository.dismissXiaomiBanner() }
  }

  fun setXiaomiAutostartConfirmed(confirmed: Boolean) {
    viewModelScope.launch { container.settingsRepository.setXiaomiAutostartConfirmed(confirmed) }
  }

  fun setXiaomiRecentsConfirmed(confirmed: Boolean) {
    viewModelScope.launch { container.settingsRepository.setXiaomiRecentsConfirmed(confirmed) }
  }

  fun onCustomAudioPicked(uri: Uri) {
    viewModelScope.launch {
      container.customAudioStore
        .saveFromUri(uri)
        .onSuccess { displayName ->
          container.settingsRepository.setCustomAudioLabel(displayName)
          container.settingsRepository.setOutputMode(OutputMode.AUDIO_FILE)
          _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_audio_saved, listOf(displayName)))
        }
        .onFailure {
          _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_audio_failed))
        }
    }
  }

  fun resetCustomAudio() {
    viewModelScope.launch {
      container.customAudioStore.clearCustomFile()
      container.settingsRepository.setCustomAudioLabel(null)
      _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_audio_reset))
    }
  }

  fun onVoicePackZipPicked(uri: Uri) {
    if (isImportingPack.value) return
    viewModelScope.launch {
      isImportingPack.value = true
      try {
        when (val result = container.voicePackRepository.importZip(uri)) {
          is VoicePackImportResult.Success -> {
            val pack = result.pack
            container.settingsRepository.setVoicePackEnabled(pack.id, true)
            container.settingsRepository.setOutputMode(OutputMode.VOICE_PACK)
            expandedPackId.value = pack.id
            _events.tryEmit(
              VoltChimeUiEvent.ShowMessage(
                R.string.msg_pack_imported,
                listOf(pack.name, pack.standardCoverageCount),
              )
            )
          }
          is VoicePackImportResult.Failure -> {
            val detail = app.getString(errorResFor(result.error))
            _events.tryEmit(
              VoltChimeUiEvent.ShowMessage(R.string.msg_pack_import_failed, listOf(detail))
            )
          }
        }
      } finally {
        isImportingPack.value = false
      }
    }
  }

  fun setVoicePackEnabled(packId: String, enabled: Boolean) {
    if (!enabled) {
      val active = container.announcementCoordinator.activeVoicePlayback.value
      if (active?.packId == packId) {
        container.announcementCoordinator.stopCurrentPlayback()
      }
    }
    viewModelScope.launch {
      container.settingsRepository.setVoicePackEnabled(packId, enabled)
      if (enabled) {
        container.settingsRepository.setOutputMode(OutputMode.VOICE_PACK)
      }
    }
  }

  fun togglePackExpanded(packId: String) {
    expandedPackId.value = if (expandedPackId.value == packId) null else packId
  }

  fun openTakeEditor(packId: String) {
    editingTakePackId.value = packId
  }

  fun closeTakeEditor() {
    val packId = editingTakePackId.value
    val active = container.announcementCoordinator.activeVoicePlayback.value
    if (packId != null && active?.packId == packId && active.isPreview) {
      container.announcementCoordinator.stopCurrentPlayback()
    }
    editingTakePackId.value = null
  }

  fun requestDeletePack(pack: VoicePack) {
    if (pack.isBuiltIn) return
    pendingDeletePack.value = pack
  }

  fun cancelDeletePack() {
    pendingDeletePack.value = null
  }

  fun confirmDeletePack() {
    val pack = pendingDeletePack.value ?: return
    pendingDeletePack.value = null
    if (pack.isBuiltIn) return
    viewModelScope.launch {
      val previousEnabledIds = uiState.value.settings.enabledVoicePackIds
      val wasEnabled = pack.id in previousEnabledIds
      container.voicePackRepository.deletePack(pack.id)
      container.settingsRepository.setVoicePackEnabled(pack.id, false)
      if (wasEnabled && previousEnabledIds.size <= 1) {
        val replacement = container.voicePackRepository.packs.value.firstOrNull()?.id
        if (replacement != null) {
          container.settingsRepository.setVoicePackEnabled(replacement, true)
        }
      }
      if (expandedPackId.value == pack.id) expandedPackId.value = null
      if (editingTakePackId.value == pack.id) editingTakePackId.value = null
      _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_pack_deleted, listOf(pack.name)))
    }
  }

  fun setShowFormatGuide(visible: Boolean) {
    showFormatGuide.value = visible
  }

  fun onExportTemplateUri(uri: Uri) {
    viewModelScope.launch {
      container.voicePackRepository
        .exportStarterTemplate(uri)
        .onSuccess {
          _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_template_exported))
        }
        .onFailure {
          _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_template_failed))
        }
    }
  }

  /**
   * Reconciles stored UI language (DataStore + boot cache) with what the platform is
   * actually rendering, so Settings always reflects the real UI language. Runs on startup
   * and on resume; no recreate is needed because the UI already renders the effective locale.
   */
  fun syncAppLanguageWithPlatform() {
    viewModelScope.launch {
      val effective = LocaleController.currentLanguage(app)
      container.settingsRepository.syncAppLanguage(effective)
    }
  }

  fun setAppLanguage(language: AppLanguage) {
    if (
      uiState.value.settings.appLanguage == language &&
        LocaleController.currentLanguage(app) == language
    ) {
      return
    }
    viewModelScope.launch {
      container.settingsRepository.setAppLanguage(language)
      val needsRecreate = LocaleController.applyLanguage(app, language)
      if (needsRecreate) {
        _events.tryEmit(VoltChimeUiEvent.RecreateForLocale)
      }
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { container.settingsRepository.setThemeMode(mode) }
  }

  fun setMuteInSilentOrDnd(muted: Boolean) {
    viewModelScope.launch { container.settingsRepository.setMuteInSilentOrDnd(muted) }
  }

  fun setSuppressDuringMedia(enabled: Boolean) {
    viewModelScope.launch { container.settingsRepository.setSuppressDuringMedia(enabled) }
  }

  fun setSuppressDuringCalls(enabled: Boolean) {
    viewModelScope.launch { container.settingsRepository.setSuppressDuringCalls(enabled) }
  }

  fun setSuppressDuringAlarms(enabled: Boolean) {
    viewModelScope.launch { container.settingsRepository.setSuppressDuringAlarms(enabled) }
  }

  fun setSuppressDuringAssistant(enabled: Boolean) {
    viewModelScope.launch { container.settingsRepository.setSuppressDuringAssistant(enabled) }
  }

  fun setDelayDuringNotification(enabled: Boolean) {
    viewModelScope.launch { container.settingsRepository.setDelayDuringNotification(enabled) }
  }

  fun setAudioChannel(channel: AudioChannel) {
    viewModelScope.launch { container.settingsRepository.setAudioChannel(channel) }
  }

  fun setAutoStartOnBoot(enabled: Boolean) {
    viewModelScope.launch { container.settingsRepository.setAutoStartOnBoot(enabled) }
  }

  fun openSystemSettings(target: SystemSettingsTarget) {
    if (target == SystemSettingsTarget.TTS_ENGINE) {
      pendingTtsRebind = true
    }
    when (XiaomiCompatHelper.openTarget(app, target)) {
      SettingsLaunchResult.OPENED_DIRECT -> Unit
      SettingsLaunchResult.OPENED_FALLBACK ->
        _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_settings_fallback))
      SettingsLaunchResult.FAILED -> {
        if (target == SystemSettingsTarget.TTS_ENGINE) pendingTtsRebind = false
        _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_settings_unavailable))
      }
    }
  }

  fun openGithubRepo() {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_REPO_URL))
    try {
      app.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
      _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_github_open_failed))
    }
  }

  fun copyGithubRepoUrl() {
    val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(
      ClipData.newPlainText(app.getString(R.string.app_name), GITHUB_REPO_URL)
    )
    _events.tryEmit(VoltChimeUiEvent.ShowMessage(R.string.msg_github_link_copied))
  }

  private fun readLiveSetupChecks(): LiveSetupChecks =
    LiveSetupChecks(
      batteryOptimization = XiaomiCompatHelper.checkBatteryOptimization(app),
      notificationsEnabled =
        checkNotificationPermission() &&
          XiaomiCompatHelper.areNotificationsActive(app, BatteryMonitorService.CHANNEL_ID),
      checkedAtMs = System.currentTimeMillis(),
    )

  private fun checkNotificationPermission(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED
  }

  @StringRes
  private fun errorResFor(error: VoicePackImportError): Int =
    when (error) {
      VoicePackImportError.INVALID_ZIP -> R.string.msg_pack_err_invalid_zip
      VoicePackImportError.MISSING_MANIFEST -> R.string.msg_pack_err_no_manifest
      VoicePackImportError.BAD_MANIFEST -> R.string.msg_pack_err_bad_manifest
      VoicePackImportError.UNSAFE_PATH -> R.string.msg_pack_err_unsafe_path
      VoicePackImportError.TOO_LARGE -> R.string.msg_pack_err_too_large
      VoicePackImportError.NO_AUDIO_FILES -> R.string.msg_pack_err_no_audio
    }

  private data class CoreTuple(
    val settings: AppSettings,
    val battery: BatterySnapshot,
    val log: List<AnnouncementEvent>,
    val packs: List<VoicePack>,
    val ttsAvail: TtsAvailability,
  )

  private data class EphemeralTuple(
    val tab: AppTab,
    val importing: Boolean,
    val silent: Boolean,
    val notifPerm: Boolean,
    val expanded: String?,
  )

  private data class LiveSetupChecks(
    val batteryOptimization: BatteryOptimizationStatus,
    val notificationsEnabled: Boolean,
    val checkedAtMs: Long,
  )

  private data class OverlayTuple(
    val deletePack: VoicePack?,
    val guide: Boolean,
    val checks: LiveSetupChecks,
    val editingTakes: String?,
  )

  private data class TakeTuple(
    val solo: Map<String, String>,
    val last: Map<String, String>,
    val active: ActiveVoicePlayback?,
  )
}
