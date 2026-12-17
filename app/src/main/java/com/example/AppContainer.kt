package com.example

import android.content.Context
import com.example.audio.AnnouncementCoordinator
import com.example.data.CustomAudioStore
import com.example.data.SettingsRepository
import com.example.data.VoicePackRepository
import com.example.domain.BatteryStateBus

/**
 * Simple manual dependency container shared across MainActivity, VoltChimeViewModel,
 * BatteryMonitorService, and BootCompletedReceiver without heavy DI frameworks.
 */
class AppContainer(appContext: Context) {
  val batteryStateBus = BatteryStateBus()
  val settingsRepository = SettingsRepository(appContext)
  val customAudioStore = CustomAudioStore(appContext)
  val voicePackRepository = VoicePackRepository(appContext)
  val announcementCoordinator =
    AnnouncementCoordinator(
      appContext = appContext,
      customAudioStore = customAudioStore,
      voicePackRepository = voicePackRepository,
      batteryStateBus = batteryStateBus,
    )
}
