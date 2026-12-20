package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.VoicePackRepository
import com.example.domain.STANDARD_BATTERY_STEPS
import com.example.domain.VoicePack
import com.example.domain.VoicePackTake
import com.example.ui.components.TactileBadge
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileButtonVariant
import com.example.ui.components.TactileDivider
import com.example.ui.components.TactilePanel
import com.example.ui.components.TactileSectionHeader
import com.example.ui.components.TactileSwitch
import com.example.ui.components.TactileWell
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.VoltChimeTheme

@Composable
fun VoicePackFormatGuideDialog(
  onExportTemplate: () -> Unit,
  onDismiss: () -> Unit,
) {
  val t = VoltChimeTheme.tactile
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = true),
  ) {
    TactilePanel(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
      TactileSectionHeader(
        title = stringResource(R.string.guide_title),
        ledColor = t.ledOrange,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(max = 420.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = stringResource(R.string.guide_intro),
          style = MaterialTheme.typography.bodySmall,
          color = t.inkSecondary,
        )

        Text(
          text = stringResource(R.string.guide_layout_label),
          style = MaterialTheme.typography.labelMedium,
          color = t.inkPrimary,
        )
        TactileWell(isLcd = true, cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
          Text(
            text = VoicePackRepository.SAMPLE_LAYOUT_TREE,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
            color = t.lcdInk,
          )
        }

        Text(
          text = stringResource(R.string.guide_manifest_label),
          style = MaterialTheme.typography.labelMedium,
          color = t.inkPrimary,
        )
        TactileWell(softFill = true, cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
          Text(
            text = VoicePackRepository.SAMPLE_MANIFEST_JSON,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
            color = t.inkPrimary,
          )
        }

        Text(
          text = stringResource(R.string.guide_multitake_label),
          style = MaterialTheme.typography.labelMedium,
          color = t.inkPrimary,
        )
        TactileWell(isLcd = true, cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
          Text(
            text = VoicePackRepository.SAMPLE_MULTITAKE_TREE,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
            color = t.lcdInk,
          )
        }
        TactileWell(softFill = true, cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
          Text(
            text = VoicePackRepository.SAMPLE_MULTITAKE_MANIFEST_JSON,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
            color = t.inkPrimary,
          )
        }

        TactileWell(softFill = true, cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
          Text(
            text = stringResource(R.string.guide_rules),
            style = MaterialTheme.typography.bodySmall,
            color = t.inkSecondary,
          )
        }
      }

      TactileDivider(modifier = Modifier.padding(vertical = 12.dp))

      TactileButton(
        text = stringResource(R.string.guide_export_template),
        onClick = onExportTemplate,
        variant = TactileButtonVariant.PRIMARY,
        leadingIcon = Icons.Filled.Download,
        modifier = Modifier.fillMaxWidth().testTag("export_template_button"),
      )
      Spacer(modifier = Modifier.height(6.dp))
      TactileButton(
        text = stringResource(R.string.guide_close),
        onClick = onDismiss,
        variant = TactileButtonVariant.SECONDARY,
        modifier = Modifier.fillMaxWidth().testTag("close_guide_button"),
      )
    }
  }
}

@Composable
fun VoicePackTakeEditorDialog(
  pack: VoicePack,
  disabledTakeIds: Set<String>,
  onPreviewTake: (Int, String) -> Unit,
  onToggleTake: (String, Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val t = VoltChimeTheme.tactile
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = true),
  ) {
    TactilePanel(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
      TactileSectionHeader(
        title = stringResource(R.string.voices_pack_takes_editor_title),
        ledColor = t.ledOrange,
        trailing = { TactileBadge(text = stringResource(R.string.voices_pack_takes_badge, pack.takes.size)) },
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = pack.name,
        style = MaterialTheme.typography.titleMedium,
        color = t.inkPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(R.string.voices_pack_takes_hint),
        style = MaterialTheme.typography.bodySmall,
        color = t.inkMuted,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(max = 440.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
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
      TactileDivider(modifier = Modifier.padding(vertical = 12.dp))
      TactileButton(
        text = stringResource(R.string.guide_close),
        onClick = onDismiss,
        variant = TactileButtonVariant.SECONDARY,
        modifier = Modifier.fillMaxWidth().testTag("close_take_editor_button"),
      )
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
fun DeleteVoicePackDialog(
  pack: VoicePack,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val t = VoltChimeTheme.tactile
  Dialog(onDismissRequest = onDismiss) {
    TactilePanel(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
      Text(
        text = stringResource(R.string.voices_pack_delete_title),
        style = MaterialTheme.typography.headlineSmall,
        color = t.inkPrimary,
      )
      Spacer(modifier = Modifier.height(8.dp))
      TactileWell(softFill = true, cornerRadius = 8.dp, contentPadding = PaddingValues(12.dp)) {
        Text(
          text = stringResource(R.string.voices_pack_delete_message, pack.name),
          style = MaterialTheme.typography.bodyMedium,
          color = t.inkSecondary,
        )
      }
      Spacer(modifier = Modifier.height(14.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TactileButton(
          text = stringResource(R.string.voices_pack_delete_cancel),
          onClick = onDismiss,
          modifier = Modifier.weight(1f).testTag("cancel_delete_pack_button"),
        )
        TactileButton(
          text = stringResource(R.string.voices_pack_delete_confirm),
          onClick = onConfirm,
          variant = TactileButtonVariant.DANGER,
          modifier = Modifier.weight(1f).testTag("confirm_delete_pack_button"),
        )
      }
    }
  }
}
