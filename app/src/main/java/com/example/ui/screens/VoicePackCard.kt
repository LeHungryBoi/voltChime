package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.domain.ActiveVoicePlayback
import com.example.domain.STANDARD_BATTERY_STEPS
import com.example.domain.VoicePack
import com.example.domain.VoicePackTake
import com.example.ui.components.LedIndicator
import com.example.ui.components.MultiTakeBar
import com.example.ui.components.TactileBadge
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileButtonVariant
import com.example.ui.components.TactileDivider
import com.example.ui.components.TactileFormatters
import com.example.ui.components.TactilePanel
import com.example.ui.components.TactileSwitch
import com.example.ui.components.TakeIndicatorDots
import com.example.ui.components.takeColorAt
import com.example.ui.theme.VoltChimeTheme
import java.util.Locale

@Composable
internal fun VoicePackCard(
  pack: VoicePack,
  isActive: Boolean,
  isExpanded: Boolean,
  disabledTakesByLevel: Map<Int, Set<String>>,
  soloTakeId: String?,
  lastPlayedTakeId: String?,
  activePlayback: ActiveVoicePlayback?,
  onSelect: () -> Unit,
  onToggleExpand: () -> Unit,
  onPreviewStep: (Int) -> Unit,
  onSelectSoloTake: (String) -> Unit,
  onToggleWholeTake: (String, Boolean) -> Unit,
  onOpenTakeEditor: () -> Unit,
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
          MultiTakeBar(
            pack = pack,
            disabledTakesByLevel = disabledTakesByLevel,
            soloTakeId = soloTakeId,
            activePlayback = activePlayback,
            lastPlayedTakeId = lastPlayedTakeId,
            onSelectSoloTake = onSelectSoloTake,
            onToggleWholeTake = onToggleWholeTake,
            modifier = Modifier.padding(bottom = 8.dp),
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          PackClipRow(
            steps = STANDARD_BATTERY_STEPS.take(5),
            pack = pack,
            disabledTakesByLevel = disabledTakesByLevel,
            soloTakeId = soloTakeId,
            activePlayback = activePlayback,
            onPreview = onPreviewStep,
          )
          PackClipRow(
            steps = STANDARD_BATTERY_STEPS.drop(5),
            pack = pack,
            disabledTakesByLevel = disabledTakesByLevel,
            soloTakeId = soloTakeId,
            activePlayback = activePlayback,
            onPreview = onPreviewStep,
          )
        }
        if (pack.isMultiTake) {
          Spacer(modifier = Modifier.height(10.dp))
          TactileButton(
            text = stringResource(R.string.voices_pack_takes_edit_button),
            onClick = onOpenTakeEditor,
            variant = TactileButtonVariant.PRIMARY,
            leadingIcon = Icons.Filled.Tune,
            modifier = Modifier.fillMaxWidth().testTag("edit_takes_${pack.id}"),
          )
        }
      }
    }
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
private fun PackClipRow(
  steps: List<Int>,
  pack: VoicePack,
  disabledTakesByLevel: Map<Int, Set<String>>,
  soloTakeId: String?,
  activePlayback: ActiveVoicePlayback?,
  onPreview: (Int) -> Unit,
) {
  val t = VoltChimeTheme.tactile
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    steps.forEach { step ->
      val disabledTakeIds = disabledTakesByLevel[step].orEmpty()
      val hasClip = pack.hasEnabledClip(step, disabledTakeIds)
      val activeTakeId =
        activePlayback?.takeIf { it.packId == pack.id && it.level == step }?.takeId
      val activeTakeIndex =
        if (activeTakeId != null) pack.takes.indexOfFirst { it.id == activeTakeId } else -1
      val activeColor = if (activeTakeIndex >= 0) t.takeColorAt(activeTakeIndex) else null
      PackClipButton(
        step = step,
        hasClip = hasClip,
        isMultiTake = pack.isMultiTake,
        takes = pack.takes,
        disabledTakeIds = disabledTakeIds,
        activeTakeId = activeTakeId,
        activeColor = activeColor,
        soloTakeId = soloTakeId,
        onClick = { onPreview(step) },
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun PackClipButton(
  step: Int,
  hasClip: Boolean,
  isMultiTake: Boolean,
  takes: List<VoicePackTake>,
  disabledTakeIds: Set<String>,
  activeTakeId: String?,
  activeColor: Color?,
  soloTakeId: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(8.dp)
  val playing = activeTakeId != null && activeColor != null
  val shadowColor =
    if (playing) activeColor.copy(alpha = 0.55f) else t.panelDropShadow
  val borderColor =
    when {
      playing -> activeColor.copy(alpha = 0.75f)
      hasClip -> t.keycapBorder
      else -> t.wellBorder
    }
  Column(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .shadow(
          elevation = if (playing) 4.dp else 1.dp,
          shape = shape,
          clip = false,
          ambientColor = shadowColor,
          spotColor = shadowColor,
        )
        .clip(shape)
        .background(
          if (hasClip) Brush.verticalGradient(listOf(t.keycapTop, t.keycapBottom))
          else Brush.verticalGradient(listOf(t.wellFillSoft, t.wellFill))
        )
        .border(1.dp, borderColor, shape)
        .clickable(role = Role.Button) { onClick() }
        .padding(vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Text(
      text = "$step%",
      style = MaterialTheme.typography.labelMedium,
      color = if (playing) activeColor else t.inkPrimary,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
      LedIndicator(
        color = if (hasClip) t.ledOrange else t.ledOff,
        glowColor = if (hasClip) t.ledOrangeGlow else Color.Transparent,
        size = 5.dp,
      )
      Spacer(modifier = Modifier.width(3.dp))
      Text(
        text =
          stringResource(
            if (hasClip) R.string.voices_pack_clip_custom else R.string.voices_pack_clip_tts
          ),
        style = MaterialTheme.typography.labelSmall,
        color = if (hasClip) t.ledOrange else t.inkMuted,
      )
    }
    if (isMultiTake) {
      TakeIndicatorDots(
        takes = takes,
        disabledTakeIds = disabledTakeIds,
        activeTakeId = activeTakeId,
        soloTakeId = soloTakeId,
      )
    }
  }
}
