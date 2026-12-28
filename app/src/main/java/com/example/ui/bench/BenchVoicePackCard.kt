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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.ActiveVoicePlayback
import com.example.domain.STANDARD_BATTERY_STEPS
import com.example.domain.VoicePack
import com.example.domain.VoicePackTake
import com.example.ui.components.TactileFormatters
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TakeColors
import java.util.Locale

@Composable
internal fun BenchVoicePackCard(
  pack: VoicePack,
  index: Int,
  isEnabled: Boolean,
  isExpanded: Boolean,
  disabledTakesByLevel: Map<Int, Set<String>>,
  soloTakeId: String?,
  lastPlayedTakeId: String?,
  activePlayback: ActiveVoicePlayback?,
  sound: BenchSoundPlayer,
  onSetEnabled: (Boolean) -> Unit,
  onToggleExpand: () -> Unit,
  onPreviewStep: (Int) -> Unit,
  onSelectSoloTake: (String) -> Unit,
  onToggleWholeTake: (String, Boolean) -> Unit,
  onOpenTakeEditor: () -> Unit,
  onRequestDelete: () -> Unit,
) {
  val c = BenchTheme.colors
  val authorText = pack.author.ifBlank { stringResource(R.string.voices_pack_unknown_author) }
  val metaText =
    stringResource(
      R.string.voices_pack_meta,
      pack.version,
      authorText,
      TactileFormatters.formatBytes(pack.sizeBytes),
    )
  val enableDescription = stringResource(R.string.voices_pack_select_cd, pack.name)
  val missingClipCount = STANDARD_BATTERY_STEPS.size - pack.standardCoverageCount

  BenchPlate(
    modifier = Modifier.testTag("voice_pack_card_${pack.id}"),
    cornerRadius = 9.dp,
    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 8.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      // Channel enable column: LED, bat switch, channel number
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BenchLed(
          color = if (isEnabled) c.ledEmerald else c.ledOff,
          lit = isEnabled,
          size = 8.dp,
        )
        BenchBatSwitch(
          checked = isEnabled,
          onCheckedChange = { next ->
            // Optional skin: voice-pack on/off uses the V2 cam-latch clunk.
            sound.camClunk(next)
            onSetEnabled(next)
          },
          modifier =
            Modifier.testTag("select_pack_${pack.id}")
              .semantics { contentDescription = enableDescription },
        )
        Text(
          text = "CH " + (index + 1).toString().padStart(2, '0'),
          style =
            TextStyle(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 7.5.sp,
              letterSpacing = 0.6.sp,
            ),
          color = c.silkDim,
          maxLines = 1,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          BenchTag(
            text =
              if (pack.isBuiltIn) stringResource(R.string.voices_pack_builtin_badge)
              else "CUSTOM",
            accent = !pack.isBuiltIn,
          )
          BenchTag(text = pack.language.uppercase(Locale.ROOT))
          if (pack.isMultiTake) {
            BenchTag(text = stringResource(R.string.voices_pack_takes_badge, pack.takes.size))
          }
          if (pack.chargingVariantCount > 0) {
            BenchTag(
              text = stringResource(R.string.voices_pack_charging_short),
              ledColor = c.ledAmber,
            )
          }
          if (missingClipCount > 0) {
            BenchTag(text = stringResource(R.string.voices_pack_clip_tts), accent = true)
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
        BenchLabel(text = pack.name, sizeSp = 14f, maxLines = 2)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = metaText,
          style =
            TextStyle(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Medium,
              fontSize = 8.5.sp,
              lineHeight = 11.sp,
              letterSpacing = 0.3.sp,
            ),
          color = c.silkMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        BenchSquareKey(
          text = if (isExpanded) "−" else "+",
          contentDescription = stringResource(R.string.voices_pack_expand_cd, pack.name),
          onClick = {
            // Expand/collapse keeps the shared relay latch (same in V1 and V2).
            sound.latch()
            onToggleExpand()
          },
          modifier = Modifier.testTag("expand_pack_${pack.id}"),
        )
        if (pack.isBuiltIn) {
          Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = null,
              tint = c.silkDim,
              modifier = Modifier.size(15.dp),
            )
          }
        } else {
          BenchSquareKey(
            icon = Icons.Filled.DeleteOutline,
            contentDescription = stringResource(R.string.voices_pack_delete_cd, pack.name),
            tint = c.ledRed,
            onClick = onRequestDelete,
            modifier = Modifier.testTag("delete_pack_${pack.id}"),
          )
        }
      }
    }

    if (isExpanded) {
      Spacer(modifier = Modifier.height(8.dp))
      BenchGroove()
      Spacer(modifier = Modifier.height(8.dp))
      if (pack.isMultiTake) {
        BenchTakeBar(
          pack = pack,
          disabledTakesByLevel = disabledTakesByLevel,
          soloTakeId = soloTakeId,
          activePlayback = activePlayback,
          lastPlayedTakeId = lastPlayedTakeId,
          sound = sound,
          onSelectSoloTake = onSelectSoloTake,
          onToggleWholeTake = onToggleWholeTake,
          modifier = Modifier.padding(bottom = 8.dp),
        )
      }
      Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        ClipRow(
          steps = STANDARD_BATTERY_STEPS.take(5),
          pack = pack,
          disabledTakesByLevel = disabledTakesByLevel,
          soloTakeId = soloTakeId,
          activePlayback = activePlayback,
          sound = sound,
          onPreview = onPreviewStep,
        )
        ClipRow(
          steps = STANDARD_BATTERY_STEPS.drop(5),
          pack = pack,
          disabledTakesByLevel = disabledTakesByLevel,
          soloTakeId = soloTakeId,
          activePlayback = activePlayback,
          sound = sound,
          onPreview = onPreviewStep,
        )
      }
      if (pack.isMultiTake) {
        Spacer(modifier = Modifier.height(8.dp))
        BenchKeycapButton(
          text = stringResource(R.string.voices_pack_takes_edit_button).uppercase(Locale.ROOT),
          onClick = {
            sound.latch()
            onOpenTakeEditor()
          },
          variant = BenchKeycapVariant.ACCENT,
          icon = Icons.Filled.Tune,
          modifier = Modifier.fillMaxWidth().testTag("edit_takes_${pack.id}"),
        )
      }
    }
  }
}

@Composable
private fun BenchSquareKey(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  text: String? = null,
  icon: ImageVector? = null,
  contentDescription: String? = null,
  tint: Color = BenchTheme.colors.keyText,
) {
  val c = BenchTheme.colors
  val shape = RoundedCornerShape(6.dp)
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(38.dp)
        .shadow(2.dp, shape, false, c.plateBevelLo, c.plateBevelLo)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(c.keyTop, c.keyBot)))
        .border(1.dp, c.keyBorder, shape)
        .clickable(role = Role.Button, onClick = onClick)
        .then(
          if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription }
          else Modifier
        ),
    contentAlignment = Alignment.Center,
  ) {
    if (icon != null) {
      Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
    } else {
      Text(
        text = text.orEmpty(),
        style =
          TextStyle(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            lineHeight = 19.sp,
          ),
        color = c.keyText,
        maxLines = 1,
      )
    }
  }
}
