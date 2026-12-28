package com.example.ui.bench

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.domain.VoicePack
import com.example.domain.VoicePackTake
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TakeColors
@Composable
internal fun BenchTakeLevelBox(
  pack: VoicePack,
  level: Int,
  levelIndex: Int,
  disabledTakeIds: Set<String>,
  activeTakeId: String?,
  pulseLevel: Int?,
  pulseToken: Int,
  sound: BenchSoundPlayer,
  onToggleTakePreview: (Int, String) -> Unit,
  onToggleTake: (Int, String, Boolean) -> Unit,
) {
  val c = BenchTheme.colors
  val even = levelIndex % 2 == 0
  val bandTop =
    if (c.isDark) (if (even) Color(0xFF272723) else Color(0xFF131312))
    else (if (even) c.plateHi else c.wellHi)
  val bandBottom =
    if (c.isDark) (if (even) Color(0xFF201F1D) else Color(0xFF0F0F0E))
    else (if (even) c.plateMid else c.wellBg)
  val pulse = remember { Animatable(0f) }
  LaunchedEffect(pulseToken) {
    if (pulseToken > 0 && pulseLevel == level) {
      pulse.snapTo(0f)
      pulse.animateTo(
        targetValue = 1f,
        animationSpec =
          keyframes {
            durationMillis = 1250
            0f at 0
            1f at 170
            0.35f at 520
            0.85f at 780
            0f at 1250
          },
      )
    }
  }
  val availableTakes =
    pack.takes.mapIndexedNotNull { index, take ->
      if (pack.hasTakeClip(take.id, level)) index to take else null
    }
  val shape = RoundedCornerShape(8.dp)
  Box(
    modifier =
      Modifier.fillMaxWidth().drawBehind {
        val v = pulse.value
        if (v > 0.01f) {
          val outer = 3.dp.toPx()
          drawRoundRect(
            color = c.ledOrange.copy(alpha = 0.35f * v),
            topLeft = Offset(-outer, -outer),
            size = Size(size.width + outer * 2f, size.height + outer * 2f),
            cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
            style = Stroke(width = 2.dp.toPx()),
          )
          drawRoundRect(
            color = c.ledOrange.copy(alpha = 0.8f * v),
            topLeft = Offset(-1.dp.toPx(), -1.dp.toPx()),
            size = Size(size.width + 2.dp.toPx(), size.height + 2.dp.toPx()),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            style = Stroke(width = 2.dp.toPx()),
          )
        }
      }
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .clip(shape)
          .background(Brush.verticalGradient(listOf(bandTop, bandBottom)))
          .border(1.dp, c.plateBorder, shape)
          .padding(start = 8.dp, end = 6.dp, top = 5.dp, bottom = 7.dp)
          .testTag("take_level_box_${pack.id}_$level"),
    ) {
      Text(
        text = "$level%",
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 0.8.sp,
            fontFeatureSettings = "tnum",
          ),
        color = c.silkStrong,
      )
      if (availableTakes.isEmpty()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.voices_pack_takes_none_on),
          style = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 11.5.sp),
          color = c.silkMuted,
        )
      } else {
        Spacer(modifier = Modifier.height(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          availableTakes.chunked(3).forEach { rowTakes ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              rowTakes.forEach { (takeIndex, take) ->
                val enabled = take.id !in disabledTakeIds
                BenchTakeTile(
                  packId = pack.id,
                  level = level,
                  takeNumber = takeIndex + 1,
                  take = take,
                  color = TakeColors[takeIndex % TakeColors.size],
                  enabled = enabled,
                  playing = activeTakeId == take.id,
                  sound = sound,
                  onToggleEnabled = { onToggleTake(level, take.id, !enabled) },
                  onTogglePlay = { onToggleTakePreview(level, take.id) },
                  modifier = Modifier.weight(1f),
                )
              }
              repeat(3 - rowTakes.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BenchTakeTile(
  packId: String,
  level: Int,
  takeNumber: Int,
  take: VoicePackTake,
  color: Color,
  enabled: Boolean,
  playing: Boolean,
  sound: BenchSoundPlayer,
  onToggleEnabled: () -> Unit,
  onTogglePlay: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  val shape = RoundedCornerShape(9.dp)
  val textAlpha = if (enabled) 1f else 0.4f
  Column(
    modifier =
      modifier
        .testTag("take_tile_${packId}_${level}_${take.id}")
        .clip(shape)
        .background(c.wellBg.copy(alpha = 0.82f))
        .border(1.dp, c.plateBorder, shape)
        .padding(start = 4.dp, end = 4.dp, top = 5.dp, bottom = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      modifier = Modifier.widthIn(max = 86.dp).fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      BenchTakeNumberButton(
        number = takeNumber,
        color = color,
        on = enabled,
        contentDescription = stringResource(R.string.voices_pack_take_switch_cd, takeNumber),
        onClick = {
          sound.switchClack(!enabled)
          onToggleEnabled()
        },
        modifier = Modifier.weight(42f).testTag("take_switch_${packId}_${level}_${take.id}"),
      )
      BenchTakePlayButton(
        color = color,
        latched = playing,
        contentDescription = stringResource(R.string.voices_pack_take_play_cd, takeNumber),
        onClick = {
          sound.keyClick()
          onTogglePlay()
        },
        modifier = Modifier.weight(38f).testTag("take_play_${packId}_${level}_${take.id}"),
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = take.label.ifBlank { stringResource(R.string.voices_pack_take_number, takeNumber) },
      style =
        TextStyle(
          fontFamily = SpaceGroteskFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp,
          lineHeight = 14.sp,
        ),
      color = c.silkStrong,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.alpha(textAlpha),
    )
    if (take.sub.isNotBlank()) {
      Text(
        text = take.sub,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 8.5.sp,
            lineHeight = 11.sp,
          ),
        color = c.silkMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 1.dp).alpha(textAlpha),
      )
    }
    BenchTakeBricks(
      color = color,
      enabled = enabled,
      modifier = Modifier.padding(top = 5.dp),
    )
  }
}

@Composable
private fun BenchTakeNumberButton(
  number: Int,
  color: Color,
  on: Boolean,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  val shape = RoundedCornerShape(8.dp)
  val height = 42.dp
  Box(
    modifier =
      modifier
        .height(height)
        .clip(shape)
        .background(
          Brush.verticalGradient(
            listOf(
              c.keyTop,
              if (on) color.copy(alpha = 0.42f) else c.keyBot,
            )
          )
        )
        .border(1.dp, if (on) color.copy(alpha = 0.85f) else c.keyBorder, shape)
        .clickable(role = Role.Switch, onClick = onClick)
        .semantics { this.contentDescription = contentDescription },
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = number.toString().padStart(2, '0'),
      style =
        TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp,
          letterSpacing = (-0.4).sp,
          fontFeatureSettings = "tnum",
        ),
      color = if (on) Color.White else c.silkMuted,
      maxLines = 1,
    )
  }
}

@Composable
private fun BenchTakePlayButton(
  color: Color,
  latched: Boolean,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  val shape = RoundedCornerShape(7.dp)
  val height = 38.dp
  Box(
    modifier =
      modifier
        .height(height)
        .clip(shape)
        .background(
          Brush.verticalGradient(
            listOf(
              c.keyTop,
              if (latched) color.copy(alpha = 0.45f) else c.keyBot,
            )
          )
        )
        .border(1.dp, if (latched) color.copy(alpha = 0.85f) else c.keyBorder, shape)
        .clickable(role = Role.Button, onClick = onClick)
        .semantics { this.contentDescription = contentDescription },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = if (latched) Icons.Filled.Pause else Icons.Filled.PlayArrow,
      contentDescription = null,
      tint = if (latched) Color.White else c.silk,
      modifier = Modifier.size(15.dp),
    )
  }
}

@Composable
private fun BenchTakeBricks(color: Color, enabled: Boolean, modifier: Modifier = Modifier) {
  val c = BenchTheme.colors
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(1.5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(5) { index ->
      val brickColor =
        if (enabled) {
          val opacity = when (index % 3) {
            1 -> 0.62f
            2 -> 0.84f
            else -> 1f
          }
          color.copy(alpha = opacity)
        } else {
          c.ledOff.copy(alpha = 0.35f)
        }
      Box(
        modifier =
          Modifier.size(width = 6.dp, height = 3.5.dp)
            .clip(RoundedCornerShape(1.dp))
            .background(brickColor)
      )
    }
  }
}
