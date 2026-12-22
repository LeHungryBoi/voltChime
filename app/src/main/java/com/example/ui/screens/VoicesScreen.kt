package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.OutputMode
import com.example.domain.STANDARD_BATTERY_STEPS
import com.example.domain.TtsAvailability
import com.example.domain.TtsLanguage
import com.example.domain.VoicePack
import com.example.ui.components.LedIndicator
import com.example.ui.components.TactileBadge
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileButtonVariant
import com.example.ui.components.TactileDivider
import com.example.ui.components.TactileFormatters
import com.example.ui.components.TactilePanel
import com.example.ui.components.TactileSectionHeader
import com.example.ui.components.TactileSegmentedControl
import com.example.ui.components.TactileSwitch
import com.example.ui.components.TactileWell
import com.example.ui.theme.VoltChimeTheme
import com.example.viewmodel.VoltChimeUiState
import java.util.Locale

@Composable
fun VoicesScreen(
  state: VoltChimeUiState,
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
      OutputMode.TTS to stringResource(R.string.mode_tts),
      OutputMode.AUDIO_FILE to stringResource(R.string.mode_audio_file),
      OutputMode.VOICE_PACK to stringResource(R.string.mode_voice_pack),
    )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item(key = "mode_selector") {
      TactilePanel(contentPadding = PaddingValues(14.dp)) {
        TactileSectionHeader(title = stringResource(R.string.voices_mode_title))
        Spacer(modifier = Modifier.height(10.dp))
        TactileSegmentedControl(
          options = modeOptions,
          selected = state.settings.outputMode,
          onSelect = onSelectMode,
          modifier = Modifier.testTag("output_mode_segmented"),
        )
      }
    }

    item(key = "active_mode_config") {
      AnimatedContent(targetState = state.settings.outputMode, label = "voice_mode_panel") { mode ->
        when (mode) {
          OutputMode.TTS ->
            TtsConfigPanel(
              language = state.settings.ttsLanguage,
              speechRate = state.settings.ttsSpeechRate,
              pitch = state.settings.ttsPitch,
              availability = state.ttsAvailability,
              onSelectLanguage = onSelectTtsLanguage,
              onChangeRate = onChangeSpeechRate,
              onChangePitch = onChangePitch,
              onResetTone = onResetTtsTone,
              onOpenSettings = onOpenTtsSettings,
              onPreview = onPreviewTts,
            )
          OutputMode.AUDIO_FILE ->
            AudioFileConfigPanel(
              customLabel = state.settings.customAudioLabel,
              onPickFile = onPickAudioFile,
              onPreview = onPreviewAudioFile,
              onReset = onResetAudioFile,
            )
          OutputMode.VOICE_PACK ->
            VoicePackHeaderPanel(
              isImporting = state.isImportingPack,
              packCount = state.voicePacks.size,
              enabledCount = state.enabledVoicePacks.size,
              onImport = onImportVoicePack,
              onOpenGuide = onOpenFormatGuide,
            )
        }
      }
    }

    if (state.settings.outputMode == OutputMode.VOICE_PACK) {
      if (state.voicePacks.isEmpty()) {
        item(key = "packs_empty") { EmptyVoicePacksPanel() }
      } else {
        items(items = state.voicePacks, key = { it.id }) { pack ->
          VoicePackCard(
            pack = pack,
            isEnabled = pack.id in state.settings.enabledVoicePackIds,
            isExpanded = pack.id == state.expandedPackId,
            disabledTakesByLevel = state.settings.disabledVoiceTakes[pack.id].orEmpty(),
            soloTakeId = state.soloTakeByPack[pack.id],
            lastPlayedTakeId = state.lastPlayedTakeByPack[pack.id],
            activePlayback = state.activeVoicePlayback,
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

@Composable
private fun TtsConfigPanel(
  language: TtsLanguage,
  speechRate: Float,
  pitch: Float,
  availability: TtsAvailability,
  onSelectLanguage: (TtsLanguage) -> Unit,
  onChangeRate: (Float) -> Unit,
  onChangePitch: (Float) -> Unit,
  onResetTone: () -> Unit,
  onOpenSettings: () -> Unit,
  onPreview: () -> Unit,
) {
  val t = VoltChimeTheme.tactile
  val langOptions =
    listOf(
      TtsLanguage.EN to stringResource(R.string.voices_tts_lang_en),
      TtsLanguage.JA to stringResource(R.string.voices_tts_lang_ja),
    )

  TactilePanel(contentPadding = PaddingValues(16.dp)) {
    TactileSectionHeader(
      title = stringResource(R.string.voices_tts_title),
      ledColor =
        when (availability) {
          TtsAvailability.AVAILABLE -> t.ledEmerald
          TtsAvailability.MISSING_DATA, TtsAvailability.UNAVAILABLE -> t.ledAmber
          TtsAvailability.CHECKING -> t.ledOff
        },
    )
    Spacer(modifier = Modifier.height(12.dp))

    Text(
      text = stringResource(R.string.voices_tts_language_label),
      style = MaterialTheme.typography.titleMedium,
      color = t.inkPrimary,
    )
    Spacer(modifier = Modifier.height(8.dp))
    TactileSegmentedControl(
      options = langOptions,
      selected = language,
      onSelect = onSelectLanguage,
      modifier = Modifier.testTag("tts_language_segmented"),
    )

    if (availability == TtsAvailability.MISSING_DATA || availability == TtsAvailability.UNAVAILABLE) {
      Spacer(modifier = Modifier.height(12.dp))
      val warnShape = RoundedCornerShape(9.dp)
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(warnShape)
            .background(t.warningFill)
            .border(1.dp, t.warningBorder, warnShape)
            .padding(12.dp)
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.WarningAmber,
              contentDescription = null,
              tint = t.warningInk,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.voices_tts_missing_title),
              style = MaterialTheme.typography.titleMedium,
              color = t.warningInk,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.voices_tts_missing_desc),
            style = MaterialTheme.typography.bodySmall,
            color = t.warningInk,
          )
          Spacer(modifier = Modifier.height(8.dp))
          TactileButton(
            text = stringResource(R.string.voices_tts_open_settings),
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth().testTag("tts_missing_open_settings"),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    TactileWell(isLcd = true, cornerRadius = 9.dp, contentPadding = PaddingValues(12.dp)) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = stringResource(R.string.voices_tts_sample_label),
          style = MaterialTheme.typography.labelSmall,
          color = t.lcdInkMuted,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = language.buildPhrase(level = 80, isCharging = false),
          style = MaterialTheme.typography.titleMedium,
          color = t.lcdInk,
        )
      }
    }

    TactileDivider(modifier = Modifier.padding(vertical = 14.dp))

    HardwareSliderRow(
      label = stringResource(R.string.voices_tts_rate_label),
      value = speechRate,
      valueRange = 0.5f..1.8f,
      onValueChange = onChangeRate,
      modifier = Modifier.testTag("slider_tts_rate"),
    )
    Spacer(modifier = Modifier.height(10.dp))
    HardwareSliderRow(
      label = stringResource(R.string.voices_tts_pitch_label),
      value = pitch,
      valueRange = 0.6f..1.5f,
      onValueChange = onChangePitch,
      modifier = Modifier.testTag("slider_tts_pitch"),
    )

    TactileDivider(modifier = Modifier.padding(vertical = 14.dp))

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      TactileButton(
        text = stringResource(R.string.voices_tts_preview),
        onClick = onPreview,
        variant = TactileButtonVariant.PRIMARY,
        leadingIcon = Icons.AutoMirrored.Filled.VolumeUp,
        modifier = Modifier.weight(1.3f).testTag("preview_tts_button"),
      )
      TactileButton(
        text = stringResource(R.string.voices_tts_reset),
        onClick = onResetTone,
        variant = TactileButtonVariant.SECONDARY,
        leadingIcon = Icons.Filled.RestartAlt,
        compact = true,
        modifier = Modifier.weight(1f).testTag("reset_tts_button"),
      )
    }
  }
}

@Composable
private fun HardwareSliderRow(
  label: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(text = label, style = MaterialTheme.typography.titleMedium, color = t.inkPrimary)
      TactileBadge(text = String.format(Locale.US, "%.2f×", value))
    }
    Spacer(modifier = Modifier.height(6.dp))
    TactileWell(
      softFill = true,
      cornerRadius = 9.dp,
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
    ) {
      Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        modifier = modifier.fillMaxWidth(),
        colors =
          SliderDefaults.colors(
            thumbColor = t.primaryBottom,
            activeTrackColor = t.primaryBottom,
            inactiveTrackColor = t.wellBorder,
          ),
      )
    }
  }
}

@Composable
private fun AudioFileConfigPanel(
  customLabel: String?,
  onPickFile: () -> Unit,
  onPreview: () -> Unit,
  onReset: () -> Unit,
) {
  val t = VoltChimeTheme.tactile
  val activeName = customLabel ?: stringResource(R.string.voices_file_builtin)

  TactilePanel(contentPadding = PaddingValues(16.dp)) {
    TactileSectionHeader(
      title = stringResource(R.string.voices_file_title),
      ledColor = t.ledOrange,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = stringResource(R.string.voices_file_desc),
      style = MaterialTheme.typography.bodySmall,
      color = t.inkMuted,
    )
    Spacer(modifier = Modifier.height(12.dp))

    TactileWell(isLcd = true, cornerRadius = 10.dp, contentPadding = PaddingValues(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(
          imageVector = Icons.Filled.AudioFile,
          contentDescription = null,
          tint = t.lcdInk,
          modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.voices_file_current_label),
            style = MaterialTheme.typography.labelSmall,
            color = t.lcdInkMuted,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = activeName,
            style = MaterialTheme.typography.titleMedium,
            color = t.lcdInk,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    TactileDivider(modifier = Modifier.padding(vertical = 14.dp))

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      TactileButton(
        text = stringResource(R.string.voices_file_pick),
        onClick = onPickFile,
        variant = TactileButtonVariant.PRIMARY,
        leadingIcon = Icons.Filled.AudioFile,
        modifier = Modifier.weight(1.5f).testTag("pick_audio_file_button"),
      )
      TactileButton(
        text = stringResource(R.string.voices_file_preview),
        onClick = onPreview,
        variant = TactileButtonVariant.SECONDARY,
        leadingIcon = Icons.Filled.PlayArrow,
        compact = true,
        modifier = Modifier.weight(1f).testTag("preview_audio_file_button"),
      )
    }

    if (customLabel != null) {
      Spacer(modifier = Modifier.height(8.dp))
      TactileButton(
        text = stringResource(R.string.voices_file_reset),
        onClick = onReset,
        variant = TactileButtonVariant.SECONDARY,
        leadingIcon = Icons.Filled.RestartAlt,
        modifier = Modifier.fillMaxWidth().testTag("reset_audio_file_button"),
      )
    }
  }
}

@Composable
private fun VoicePackHeaderPanel(
  isImporting: Boolean,
  packCount: Int,
  enabledCount: Int,
  onImport: () -> Unit,
  onOpenGuide: () -> Unit,
) {
  val t = VoltChimeTheme.tactile
  TactilePanel(contentPadding = PaddingValues(16.dp)) {
    TactileSectionHeader(
      title = stringResource(R.string.voices_pack_title),
      ledColor = if (packCount > 0) t.ledEmerald else t.ledOff,
      trailing = { TactileBadge(text = "$packCount") },
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = stringResource(R.string.voices_pack_desc),
      style = MaterialTheme.typography.bodySmall,
      color = t.inkMuted,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = stringResource(R.string.voices_pack_enabled_count, enabledCount, packCount),
      style = MaterialTheme.typography.labelSmall,
      color = if (enabledCount > 0) t.ledOrange else t.inkMuted,
    )
    Spacer(modifier = Modifier.height(12.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      TactileButton(
        text =
          stringResource(
            if (isImporting) R.string.voices_pack_importing else R.string.voices_pack_import
          ),
        onClick = onImport,
        enabled = !isImporting,
        variant = TactileButtonVariant.PRIMARY,
        leadingIcon = Icons.Filled.FolderZip,
        modifier = Modifier.weight(1.4f).testTag("import_voice_pack_button"),
      )
      TactileButton(
        text = stringResource(R.string.voices_pack_guide),
        onClick = onOpenGuide,
        variant = TactileButtonVariant.SECONDARY,
        leadingIcon = Icons.AutoMirrored.Filled.HelpOutline,
        compact = true,
        modifier = Modifier.weight(1f).testTag("open_format_guide_button"),
      )
    }
  }
}

@Composable
private fun EmptyVoicePacksPanel() {
  val t = VoltChimeTheme.tactile
  TactilePanel(contentPadding = PaddingValues(16.dp)) {
    TactileWell(
      softFill = true,
      cornerRadius = 10.dp,
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 22.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(
          imageVector = Icons.Filled.FolderZip,
          contentDescription = null,
          tint = t.inkMuted,
          modifier = Modifier.size(34.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = stringResource(R.string.voices_pack_empty_title),
          style = MaterialTheme.typography.titleMedium,
          color = t.inkPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.voices_pack_empty_desc),
          style = MaterialTheme.typography.bodySmall,
          color = t.inkMuted,
        )
      }
    }
  }
}
