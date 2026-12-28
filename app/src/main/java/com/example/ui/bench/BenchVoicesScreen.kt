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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.OutputMode
import com.example.domain.TtsAvailability
import com.example.domain.TtsLanguage
import com.example.domain.VoicePack
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.viewmodel.VoltChimeUiState
import java.util.Locale
import kotlin.math.abs

@Composable
fun BenchVoicesScreen(
  state: VoltChimeUiState,
  sound: BenchSoundPlayer,
  onSelectMode: (OutputMode) -> Unit,
  onSelectTtsLanguage: (TtsLanguage) -> Unit,
  onChangeSpeechRate: (Float) -> Unit,
  onChangePitch: (Float) -> Unit,
  onResetTtsTone: () -> Unit,
  onOpenTtsSettings: () -> Unit,
  onPreviewTts: () -> Unit,
  onPickAudioFile: () -> Unit,
  onPreviewAudioFile: () -> Unit,
  onResetAudioFile: () -> Unit,
  onImportVoicePack: () -> Unit,
  onOpenFormatGuide: () -> Unit,
  onSetPackEnabled: (String, Boolean) -> Unit,
  onTogglePackExpanded: (String) -> Unit,
  onPreviewPackStep: (String, Int) -> Unit,
  onSelectSoloTake: (String, String) -> Unit,
  onToggleWholeTake: (String, String, Boolean) -> Unit,
  onRequestDeletePack: (VoicePack) -> Unit,
  onOpenTakeEditor: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val modeOptions =
    listOf(
      OutputMode.VOICE_PACK to stringResource(R.string.mode_voice_pack),
      OutputMode.TTS to stringResource(R.string.mode_tts),
      OutputMode.AUDIO_FILE to stringResource(R.string.mode_audio_file),
    )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "mode_plate") {
      BenchPlate(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        BenchSilkHeader(title = stringResource(R.string.voices_mode_title), trailing = "SELECTOR")
        BenchInterlockRow(
          options = modeOptions,
          selected = state.settings.outputMode,
          onSelect = { mode ->
            sound.latch()
            onSelectMode(mode)
          },
          modifier = Modifier.testTag("output_mode_segmented"),
        )
      }
    }

    when (state.settings.outputMode) {
      OutputMode.TTS ->
        item(key = "tts_plate") {
          BenchTtsPlate(
            language = state.settings.ttsLanguage,
            speechRate = state.settings.ttsSpeechRate,
            pitch = state.settings.ttsPitch,
            availability = state.ttsAvailability,
            sound = sound,
            onSelectLanguage = onSelectTtsLanguage,
            onChangeRate = onChangeSpeechRate,
            onChangePitch = onChangePitch,
            onResetTone = onResetTtsTone,
            onOpenSettings = onOpenTtsSettings,
            onPreview = onPreviewTts,
          )
        }
      OutputMode.AUDIO_FILE ->
        item(key = "audio_file_plate") {
          BenchAudioFilePlate(
            customLabel = state.settings.customAudioLabel,
            sound = sound,
            onPickFile = onPickAudioFile,
            onPreview = onPreviewAudioFile,
            onReset = onResetAudioFile,
          )
        }
      OutputMode.VOICE_PACK -> {
        item(key = "pack_header_plate") {
          BenchPackHeaderPlate(
            isImporting = state.isImportingPack,
            packCount = state.voicePacks.size,
            enabledCount = state.enabledVoicePacks.size,
            sound = sound,
            onImport = onImportVoicePack,
            onOpenGuide = onOpenFormatGuide,
          )
        }
        if (state.voicePacks.isEmpty()) {
          item(key = "packs_empty") {
            BenchPlate(contentPadding = PaddingValues(16.dp)) {
              BenchLabel(text = stringResource(R.string.voices_pack_empty_title), sizeSp = 14f)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = stringResource(R.string.voices_pack_empty_desc),
                style = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 12.sp, lineHeight = 17.sp),
                color = BenchTheme.colors.silkMuted,
              )
            }
          }
        } else {
          itemsIndexed(
            items = state.voicePacks,
            key = { _, pack -> pack.id },
          ) { index, pack ->
            BenchVoicePackCard(
              pack = pack,
              index = index,
              isEnabled = pack.id in state.settings.enabledVoicePackIds,
              isExpanded = pack.id == state.expandedPackId,
              disabledTakesByLevel = state.settings.disabledVoiceTakes[pack.id].orEmpty(),
              soloTakeId = state.soloTakeByPack[pack.id],
              lastPlayedTakeId = state.lastPlayedTakeByPack[pack.id],
              activePlayback = state.activeVoicePlayback,
              sound = sound,
              onSetEnabled = { enabled -> onSetPackEnabled(pack.id, enabled) },
              onToggleExpand = { onTogglePackExpanded(pack.id) },
              onPreviewStep = { step -> onPreviewPackStep(pack.id, step) },
              onSelectSoloTake = { takeId -> onSelectSoloTake(pack.id, takeId) },
              onToggleWholeTake = { takeId, enabled ->
                onToggleWholeTake(pack.id, takeId, enabled)
              },
              onOpenTakeEditor = { onOpenTakeEditor(pack.id) },
              onRequestDelete = { onRequestDeletePack(pack) },
            )
          }
        }
      }
    }
  }
}


@Composable
private fun BenchPackHeaderPlate(
  isImporting: Boolean,
  packCount: Int,
  enabledCount: Int,
  sound: BenchSoundPlayer,
  onImport: () -> Unit,
  onOpenGuide: () -> Unit,
) {
  BenchPlate(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
    BenchSilkHeader(title = stringResource(R.string.voices_pack_title), trailing = "RACK BUS A")
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BenchMiniVfd(
        label = "ENABLED",
        value =
          String.format(
            Locale.US,
            "%02d / %02d",
            enabledCount,
            packCount,
          ),
        valueSizeSp = 13f,
      )
      Spacer(modifier = Modifier.weight(1f))
      BenchKeycapButton(
        text =
          stringResource(
            if (isImporting) R.string.voices_pack_importing else R.string.voices_pack_import
          ).uppercase(Locale.ROOT),
        onClick = {
          sound.keyClick()
          onImport()
        },
        icon = Icons.Filled.FolderZip,
        enabled = !isImporting,
        compact = true,
        modifier = Modifier.testTag("import_voice_pack_button"),
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    BenchKeycapButton(
      text = stringResource(R.string.voices_pack_guide).uppercase(Locale.ROOT),
      onClick = {
        sound.latch()
        onOpenGuide()
      },
      icon = Icons.AutoMirrored.Filled.HelpOutline,
      compact = true,
      modifier = Modifier.fillMaxWidth().testTag("open_format_guide_button"),
    )
  }
}
