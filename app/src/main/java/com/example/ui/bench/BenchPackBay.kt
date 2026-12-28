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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.ActiveVoicePlayback
import com.example.domain.VoicePack
import com.example.domain.VoicePackTake
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TakeColors
@Composable
internal fun BenchTakeBar(
  pack: VoicePack,
  disabledTakesByLevel: Map<Int, Set<String>>,
  soloTakeId: String?,
  activePlayback: ActiveVoicePlayback?,
  lastPlayedTakeId: String?,
  sound: BenchSoundPlayer,
  onSelectSoloTake: (String) -> Unit,
  onToggleWholeTake: (String, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val takes = pack.takes
  val activeTake = activePlayback?.takeIf { it.packId == pack.id }
  val activeTakeId =
    activeTake?.let { playback ->
      playback.takeId?.takeIf { takeId ->
        takeId !in disabledTakesByLevel[playback.level].orEmpty()
      }
    }
  val currentTakeId =
    soloTakeId
      ?: activeTakeId
      ?: lastPlayedTakeId?.takeIf { pack.isTakeEnabledAnywhere(it, disabledTakesByLevel) }
  val currentTakeIndex = takes.indexOfFirst { it.id == currentTakeId }
  val currentTake = takes.getOrNull(currentTakeIndex)
  val currentEnabled =
    currentTake != null && pack.isTakeEnabledAnywhere(currentTake.id, disabledTakesByLevel)
  val readout =
    when {
      soloTakeId != null -> "T" + (takes.indexOfFirst { it.id == soloTakeId } + 1)
      currentTakeIndex >= 0 -> "T" + (currentTakeIndex + 1)
      else -> "CYCLE"
    }

  BenchWell(
    cornerRadius = 7.dp,
    contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        takes.forEachIndexed { takeIndex, take ->
          val color = TakeColors[takeIndex % TakeColors.size]
          val selected = soloTakeId == take.id
          val enabledAnywhere = pack.isTakeEnabledAnywhere(take.id, disabledTakesByLevel)
          val dim = !enabledAnywhere && !selected
          val shape = RoundedCornerShape(5.dp)
          Box(
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 34.dp)
                .alpha(if (dim) 0.4f else 1f)
                .clip(shape)
                .background(
                  if (selected) {
                    Brush.verticalGradient(listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0.28f)))
                  } else {
                    Brush.verticalGradient(listOf(BenchTheme.colors.keyTop, BenchTheme.colors.keyBot))
                  }
                )
                .border(1.dp, if (selected) color else BenchTheme.colors.keyBorder, shape)
                .clickable(role = Role.Button) {
                  sound.keyClick()
                  onSelectSoloTake(take.id)
                }
                .testTag("take_bar_${pack.id}_${take.id}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = (takeIndex + 1).toString(),
              style =
                TextStyle(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                  fontFeatureSettings = "tnum",
                ),
              color = if (selected) Color.White else BenchTheme.colors.keyText,
              maxLines = 1,
            )
          }
        }
      }
      Spacer(modifier = Modifier.width(4.dp))
      BenchMiniVfd(label = null, value = readout, valueSizeSp = 10.5f)
      Spacer(modifier = Modifier.width(4.dp))
      if (currentTake != null) {
        BenchRockerSwitch(
          checked = currentEnabled,
          onCheckedChange = { checked ->
            sound.switchClack(checked)
            onToggleWholeTake(currentTake.id, checked)
          },
          contentDescription =
            stringResource(R.string.voices_pack_take_whole_toggle_cd, currentTakeIndex + 1),
          modifier = Modifier.testTag("take_whole_toggle_${pack.id}_${currentTake.id}"),
        )
      } else {
        Spacer(modifier = Modifier.size(width = 38.dp, height = 24.dp))
      }
    }
  }
}

@Composable
internal fun ClipRow(
  steps: List<Int>,
  pack: VoicePack,
  disabledTakesByLevel: Map<Int, Set<String>>,
  soloTakeId: String?,
  activePlayback: ActiveVoicePlayback?,
  sound: BenchSoundPlayer,
  onPreview: (Int) -> Unit,
) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    steps.forEach { step ->
      val disabledTakeIds = disabledTakesByLevel[step].orEmpty()
      val hasClip = pack.hasEnabledClip(step, disabledTakeIds)
      val activeTakeId =
        activePlayback?.takeIf { it.packId == pack.id && it.level == step }?.takeId
      val activeTakeIndex =
        if (activeTakeId != null) pack.takes.indexOfFirst { it.id == activeTakeId } else -1
      val activeColor = if (activeTakeIndex >= 0) TakeColors[activeTakeIndex % TakeColors.size] else null
      BenchClipKey(
        step = step,
        hasClip = hasClip,
        isMultiTake = pack.isMultiTake,
        takes = pack.takes,
        disabledTakeIds = disabledTakeIds,
        activeTakeId = activeTakeId,
        activeColor = activeColor,
        soloTakeId = soloTakeId,
        onClick = {
          sound.keyClick()
          onPreview(step)
        },
        modifier = Modifier.weight(1f).testTag("bench_clip_${pack.id}_$step"),
      )
    }
  }
}

@Composable
private fun BenchClipKey(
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
  val c = BenchTheme.colors
  val shape = RoundedCornerShape(6.dp)
  val playing = activeTakeId != null && activeColor != null
  val borderColor =
    when {
      playing -> activeColor.copy(alpha = 0.85f)
      hasClip -> c.keyBorder
      else -> c.plateBorder
    }
  val cd = stringResource(R.string.monitor_step_cd, step)
  Column(
    modifier =
      modifier
        .heightIn(min = 46.dp)
        .shadow(if (playing) 3.dp else 1.dp, shape, false, activeColor?.copy(alpha = 0.5f) ?: c.plateBevelLo, c.plateBevelLo)
        .clip(shape)
        .background(
          if (hasClip) Brush.verticalGradient(listOf(c.keyTop, c.keyBot))
          else Brush.verticalGradient(listOf(c.wellHi, c.wellBg))
        )
        .border(1.dp, borderColor, shape)
        .semantics { contentDescription = cd }
        .clickable(role = Role.Button, onClick = onClick)
        .padding(vertical = 5.dp, horizontal = 2.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      BenchLed(
        color = if (hasClip) (activeColor ?: c.ledOrange) else c.ledOff,
        lit = hasClip,
        size = 5.dp,
      )
      Spacer(modifier = Modifier.width(3.dp))
      Text(
        text = step.toString(),
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            lineHeight = 12.sp,
            fontFeatureSettings = "tnum",
          ),
        color = if (playing) activeColor else if (hasClip) c.keyText else c.silkMuted,
        maxLines = 1,
      )
    }
    if (isMultiTake) {
      Row(
        modifier = Modifier.padding(top = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        takes.forEachIndexed { index, take ->
          val on = take.id !in disabledTakeIds
          val muted = soloTakeId != null && soloTakeId != take.id
          val active = activeTakeId == take.id && on
          val color = TakeColors[index % TakeColors.size]
          Box(
            modifier =
              Modifier.size(if (active) 5.dp else 4.dp)
                .clip(RoundedCornerShape(50))
                .background(
                  when {
                    !on -> c.ledOff.copy(alpha = 0.55f)
                    muted -> color.copy(alpha = 0.22f)
                    active -> color.copy(alpha = 0.95f)
                    else -> color
                  }
                )
          )
        }
      }
    }
  }
}
