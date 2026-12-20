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
import androidx.compose.ui.draw.alpha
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
import com.example.domain.VoicePackTake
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
  onSelectPack: (String) -> Unit,
  onTogglePackExpanded: (String) -> Unit,
  onPreviewPackStep: (String, Int) -> Unit,
  onRequestDeletePack: (VoicePack) -> Unit,
  onPreviewPackTake: (String, Int, String) -> Unit,
  onTogglePackTake: (String, String, Boolean) -> Unit,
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
            isActive = pack.id == state.settings.activeVoicePackId,
            isExpanded = pack.id == state.expandedPackId,
            disabledTakeIds = state.settings.disabledVoiceTakes[pack.id].orEmpty(),
            onSelect = { onSelectPack(pack.id) },
            onToggleExpand = { onTogglePackExpanded(pack.id) },
            onPreviewStep = { step -> onPreviewPackStep(pack.id, step) },
            onPreviewTake = { level, takeId -> onPreviewPackTake(pack.id, level, takeId) },
            onToggleTake = { takeId, enabled -> onTogglePackTake(pack.id, takeId, enabled) },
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

@Composable
private fun VoicePackCard(
  pack: VoicePack,
  isActive: Boolean,
  isExpanded: Boolean,
  disabledTakeIds: Set<String>,
  onSelect: () -> Unit,
  onToggleExpand: () -> Unit,
  onPreviewStep: (Int) -> Unit,
  onPreviewTake: (Int, String) -> Unit,
  onToggleTake: (String, Boolean) -> Unit,
  onRequestDelete: () -> Unit,
) {
  val t = VoltChimeTheme.tactile
  val authorText = pack.author.ifBlank { stringResource(R.string.voices_pack_unknown_author) }
  val metaText =
    stringResource(
      R.string.voices_pack_meta,
      pack.version,
      authorText,
      TactileFormatters.formatBytes(pack.sizeBytes),
    )
  val selectDescription = stringResource(R.string.voices_pack_select_cd, pack.name)

  TactilePanel(
    borderColor = if (isActive) t.primaryBorder else t.panelBorder,
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    modifier = Modifier.testTag("voice_pack_card_${pack.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = pack.name,
        style = MaterialTheme.typography.titleMedium,
        color = t.inkPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(modifier = Modifier.width(6.dp))
      PackIndicatorCluster(pack = pack)
      Spacer(modifier = Modifier.width(6.dp))
      // Mixer-style channel switch at the top-right corner, under the right thumb.
      LedIndicator(
        color = if (isActive) t.ledOrange else t.ledOff,
        glowColor = if (isActive) t.ledOrangeGlow else Color.Transparent,
        size = 12.dp,
      )
      Spacer(modifier = Modifier.width(4.dp))
      TactileSwitch(
        checked = isActive,
        onCheckedChange = { checked -> if (checked) onSelect() },
        activeLedColor = t.ledOrange,
        modifier =
          Modifier.testTag("select_pack_${pack.id}")
            .semantics { contentDescription = selectDescription },
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = metaText,
      style = MaterialTheme.typography.bodySmall,
      color = t.inkMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )

    Spacer(modifier = Modifier.height(8.dp))

    // Description fills the bottom of the card; expand/delete stay right-aligned behind a
    // vertical separator for right-thumb reach.
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (pack.description.isNotBlank()) {
        Text(
          text = pack.description,
          style = MaterialTheme.typography.bodySmall,
          color = t.inkSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        PackActionSeparator()
        Spacer(modifier = Modifier.width(2.dp))
      } else {
        Spacer(modifier = Modifier.weight(1f))
      }
      IconButton(
        onClick = onToggleExpand,
        modifier = Modifier.testTag("expand_pack_${pack.id}"),
      ) {
        Icon(
          imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
          contentDescription = stringResource(R.string.voices_pack_expand_cd, pack.name),
          tint = t.inkPrimary,
          modifier = Modifier.size(22.dp),
        )
      }
      if (!pack.isBuiltIn) {
        IconButton(
          onClick = onRequestDelete,
          modifier = Modifier.testTag("delete_pack_${pack.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = stringResource(R.string.voices_pack_delete_cd, pack.name),
            tint = t.dangerInk,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }

    AnimatedVisibility(visible = isExpanded) {
      Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        TactileDivider()
        Spacer(modifier = Modifier.height(10.dp))
        if (pack.isMultiTake) {
          MultiTakeEditor(
            pack = pack,
            disabledTakeIds = disabledTakeIds,
            onPreviewTake = onPreviewTake,
            onToggleTake = onToggleTake,
          )
        } else {
          Text(
            text = stringResource(R.string.voices_pack_clips_hint),
            style = MaterialTheme.typography.bodySmall,
            color = t.inkMuted,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PackClipRow(
              steps = STANDARD_BATTERY_STEPS.take(5),
              pack = pack,
              onPreview = onPreviewStep,
            )
            PackClipRow(
              steps = STANDARD_BATTERY_STEPS.drop(5),
              pack = pack,
              onPreview = onPreviewStep,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MultiTakeEditor(
  pack: VoicePack,
  disabledTakeIds: Set<String>,
  onPreviewTake: (Int, String) -> Unit,
  onToggleTake: (String, Boolean) -> Unit,
) {
  val t = VoltChimeTheme.tactile
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = stringResource(R.string.voices_pack_takes_hint),
      style = MaterialTheme.typography.bodySmall,
      color = t.inkMuted,
    )
    STANDARD_BATTERY_STEPS.forEach { level ->
      if (pack.takes.any { pack.hasTakeClip(it.id, level) }) {
        TakeLevelBox(
          pack = pack,
          level = level,
          disabledTakeIds = disabledTakeIds,
          onPreviewTake = onPreviewTake,
          onToggleTake = onToggleTake,
        )
      }
    }
  }
}

@Composable
private fun TakeLevelBox(
  pack: VoicePack,
  level: Int,
  disabledTakeIds: Set<String>,
  onPreviewTake: (Int, String) -> Unit,
  onToggleTake: (String, Boolean) -> Unit,
) {
  val t = VoltChimeTheme.tactile
  val takeCount = pack.takes.count { pack.hasTakeClip(it.id, level) }
  val enabledCount =
    pack.takes.count { pack.hasTakeClip(it.id, level) && it.id !in disabledTakeIds }
  TactileWell(
    softFill = true,
    cornerRadius = 10.dp,
    contentPadding = PaddingValues(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
    modifier = Modifier.fillMaxWidth().testTag("take_level_box_${pack.id}_$level"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "$level%",
          style = MaterialTheme.typography.titleMedium,
          color = t.inkPrimary,
        )
        TactileBadge(
          text = stringResource(R.string.voices_pack_takes_on, enabledCount, takeCount),
          ledColor = if (enabledCount > 0) t.ledOrange else t.ledOff,
          backgroundColor = t.wellFillSoft,
          borderColor = t.wellBorder,
          textColor = t.inkPrimary,
        )
      }
      if (enabledCount == 0) {
        Text(
          text = stringResource(R.string.voices_pack_takes_none_on),
          style = MaterialTheme.typography.bodySmall,
          color = t.inkMuted,
        )
      }
      Spacer(modifier = Modifier.height(2.dp))
      pack.takes.forEachIndexed { index, take ->
        if (pack.hasTakeClip(take.id, level)) {
          TakeRow(
            packId = pack.id,
            level = level,
            takeNumber = index + 1,
            take = take,
            enabled = take.id !in disabledTakeIds,
            onPreview = { onPreviewTake(level, take.id) },
            onToggle = { checked -> onToggleTake(take.id, checked) },
          )
        }
      }
    }
  }
}

@Composable
private fun TakeRow(
  packId: String,
  level: Int,
  takeNumber: Int,
  take: VoicePackTake,
  enabled: Boolean,
  onPreview: () -> Unit,
  onToggle: (Boolean) -> Unit,
) {
  val t = VoltChimeTheme.tactile
  val takeName = stringResource(R.string.voices_pack_take_number, takeNumber)
  val switchDescription = stringResource(R.string.voices_pack_take_switch_cd, takeNumber)
  Row(
    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(
      modifier = Modifier.weight(1f).padding(end = 4.dp).alpha(if (enabled) 1f else 0.45f)
    ) {
      Text(
        text = takeName,
        style = MaterialTheme.typography.titleMedium,
        color = t.inkPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (take.label.isNotBlank()) {
        Text(
          text = take.label,
          style = MaterialTheme.typography.labelSmall,
          color = t.inkMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    IconButton(
      onClick = onPreview,
      modifier = Modifier.testTag("take_play_${packId}_${level}_${take.id}"),
    ) {
      Icon(
        imageVector = Icons.Filled.PlayArrow,
        contentDescription = stringResource(R.string.voices_pack_take_play_cd, takeNumber),
        tint = t.inkPrimary,
        modifier = Modifier.size(24.dp),
      )
    }
    TactileSwitch(
      checked = enabled,
      onCheckedChange = onToggle,
      activeLedColor = t.ledOrange,
      modifier =
        Modifier.testTag("take_switch_${packId}_${level}_${take.id}")
          .semantics { contentDescription = switchDescription },
    )
  }
}

@Composable
private fun PackActionSeparator() {
  val t = VoltChimeTheme.tactile
  Row {
    Box(modifier = Modifier.width(1.dp).height(26.dp).background(t.grooveDark))
    Box(modifier = Modifier.width(1.dp).height(26.dp).background(t.grooveLight))
  }
}

@Composable
private fun PackIndicatorCluster(pack: VoicePack) {
  val t = VoltChimeTheme.tactile
  val missingClipCount = STANDARD_BATTERY_STEPS.size - pack.standardCoverageCount
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    TactileBadge(
      text = pack.language.uppercase(Locale.ROOT),
      backgroundColor = t.wellFillSoft,
      borderColor = t.wellBorder,
      textColor = t.inkPrimary,
    )
    if (pack.isBuiltIn) {
      TactileBadge(
        text = stringResource(R.string.voices_pack_builtin_badge),
        ledColor = t.ledEmerald,
        backgroundColor = t.wellFillSoft,
        borderColor = t.wellBorder,
        textColor = t.inkPrimary,
      )
    }
    if (pack.isMultiTake) {
      TactileBadge(
        text = stringResource(R.string.voices_pack_takes_badge, pack.takes.size),
        backgroundColor = t.wellFillSoft,
        borderColor = t.wellBorder,
        textColor = t.inkPrimary,
      )
    }
    if (pack.chargingVariantCount > 0) {
      PackChargingIndicator(chargingCount = pack.chargingVariantCount)
    }
    if (missingClipCount > 0) {
      Icon(
        imageVector = Icons.Filled.WarningAmber,
        contentDescription = stringResource(R.string.voices_pack_missing_cd, missingClipCount),
        tint = t.ledAmber,
        modifier = Modifier.size(14.dp),
      )
    }
  }
}

@Composable
private fun PackChargingIndicator(chargingCount: Int) {
  val t = VoltChimeTheme.tactile
  val description = stringResource(R.string.voices_pack_charging_cd, chargingCount)
  val shape = RoundedCornerShape(6.dp)
  Row(
    modifier =
      Modifier.clip(shape)
        .background(t.wellFillSoft)
        .border(1.dp, t.wellBorder, shape)
        .padding(horizontal = 6.dp, vertical = 4.dp)
        .clearAndSetSemantics { contentDescription = description },
    verticalAlignment = Alignment.CenterVertically,
  ) {
    LedIndicator(color = t.ledAmber, glowColor = t.ledAmberGlow, size = 8.dp)
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = stringResource(R.string.voices_pack_charging_short),
      style = MaterialTheme.typography.labelSmall,
      color = t.inkPrimary,
      maxLines = 1,
    )
  }
}

@Composable
private fun PackClipRow(steps: List<Int>, pack: VoicePack, onPreview: (Int) -> Unit) {
  val t = VoltChimeTheme.tactile
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    steps.forEach { step ->
      val hasClip = pack.hasStandardClip(step)
      val shape = RoundedCornerShape(8.dp)
      Column(
        modifier =
          Modifier.weight(1f)
            .heightIn(min = 48.dp)
            .shadow(1.dp, shape, false, t.panelDropShadow, t.panelDropShadow)
            .clip(shape)
            .background(
              if (hasClip) Brush.verticalGradient(listOf(t.keycapTop, t.keycapBottom))
              else Brush.verticalGradient(listOf(t.wellFillSoft, t.wellFill))
            )
            .border(1.dp, if (hasClip) t.keycapBorder else t.wellBorder, shape)
            .clickable(role = Role.Button) { onPreview(step) }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          text = "$step%",
          style = MaterialTheme.typography.labelMedium,
          color = t.inkPrimary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          LedIndicator(color = if (hasClip) t.ledOrange else t.ledOff, size = 5.dp)
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text =
              stringResource(
                if (hasClip) R.string.voices_pack_clip_custom else R.string.voices_pack_clip_tts
              ),
            style = MaterialTheme.typography.labelSmall,
            color = if (hasClip) (if (t.isDark) t.ledOrange else t.primaryBottom) else t.inkMuted,
          )
        }
      }
    }
  }
}
