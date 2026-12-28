package com.example.ui.bench

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.domain.AppSettings
import com.example.domain.BatterySnapshot
import com.example.domain.OutputMode
import com.example.domain.UiSkin
import com.example.viewmodel.VoltChimeUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1600dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BenchSkinUiTest {

  @get:Rule val composeRule = createComposeRule()

  private fun benchState(
    settings: AppSettings = AppSettings(),
    battery: BatterySnapshot = BatterySnapshot(),
  ): VoltChimeUiState =
    VoltChimeUiState(
      settings = settings,
      battery = battery,
      isXiaomiDevice = false,
      hasNotificationPermission = true,
    )

  @Test
  fun monitorRendersVfdReadoutAndPreviewsNearestStep() {
    var previewed: Int? = null
    val state =
      benchState(
        settings =
          AppSettings(
            monitoringEnabled = true,
            outputMode = OutputMode.VOICE_PACK,
            uiSkin = UiSkin.BENCH_CONSOLE,
          ),
        battery = BatterySnapshot(level = 80, isCharging = false, serviceRunning = true),
      )
    composeRule.setContent {
      CompositionLocalProvider(LocalBenchColors provides DarkBenchColors) {
        BenchMonitorScreen(
          state = state,
          sound = BenchSoundPlayer(),
          onToggleMonitoring = {},
          onToggleDischarging = {},
          onToggleCharging = {},
          onSelectInterval = {},
          onPreviewStep = { previewed = it },
          onTogglePaused = {},
          onOpenXiaomiGuide = {},
          onDismissXiaomiBanner = {},
        )
      }
    }
    composeRule.onNodeWithTag("battery_level_readout").assertIsDisplayed()
    composeRule.onNodeWithTag("step_key_80").performClick()
    assertEquals(80, previewed)
  }

  @Test
  fun benchSettingsOffersTactileAndBenchSkinChoices() {
    var picked: UiSkin? = null
    val state = benchState(settings = AppSettings(uiSkin = UiSkin.BENCH_CONSOLE))
    composeRule.setContent {
      CompositionLocalProvider(LocalBenchColors provides DarkBenchColors) {
        BenchSettingsScreen(
          state = state,
          sound = BenchSoundPlayer(),
          onSelectLanguage = {},
          onSelectThemeMode = {},
          onSelectSkin = { picked = it },
          onToggleMuteDnd = {},
          onToggleAutoStart = {},
          onSelectAudioChannel = {},
          onToggleAnnounceOnlyWhenLocked = {},
          onToggleSuppressMedia = {},
          onToggleSuppressCalls = {},
          onToggleSuppressAlarms = {},
          onToggleSuppressAssistant = {},
          onToggleDelayNotifications = {},
          onOpenSettings = {},
          onToggleAutostartConfirmed = {},
          onToggleRecentsConfirmed = {},
          onRequestNotificationPermission = {},
          onOpenGithubRepo = {},
          onCopyGithubRepoUrl = {},
        )
      }
    }
    composeRule.onNodeWithTag("ui_skin_segmented").assertIsDisplayed()
    composeRule.onNodeWithText("Tactile").performClick()
    assertEquals(UiSkin.TACTILE, picked)
  }

  @Test
  fun voicePackCardExpandsIntoClipGrid() {
    val pack =
      com.example.domain.VoicePack(
        id = "default_en",
        name = "Standard English",
        author = "VoltChime",
        version = "1.1",
        language = "EN",
        description = "",
        clips = mapOf("80" to "80.mp3"),
        sizeBytes = 1024L,
        importedAtEpochMs = 0L,
        isBuiltIn = true,
      )
    var expanded = false
    composeRule.setContent {
      CompositionLocalProvider(LocalBenchColors provides DarkBenchColors) {
        BenchVoicePackCard(
          pack = pack,
          index = 0,
          isEnabled = true,
          isExpanded = false,
          disabledTakesByLevel = emptyMap(),
          soloTakeId = null,
          lastPlayedTakeId = null,
          activePlayback = null,
          sound = BenchSoundPlayer(),
          onSetEnabled = {},
          onToggleExpand = { expanded = true },
          onPreviewStep = {},
          onSelectSoloTake = {},
          onToggleWholeTake = { _, _ -> },
          onOpenTakeEditor = {},
          onRequestDelete = {},
        )
      }
    }
    composeRule.onNodeWithTag("voice_pack_card_default_en").assertIsDisplayed()
    composeRule.onNodeWithTag("expand_pack_default_en").performClick()
    assertEquals(true, expanded)
  }
}
