package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.ActiveVoicePlayback
import com.example.domain.VoicePack
import com.example.domain.VoicePackTake
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TactileColors
import com.example.ui.theme.VoltChimeTheme

/** Cycles the vivid per-take palette by declared take index. */
fun TactileColors.takeColorAt(index: Int): Color {
  val palette = takeColors
  if (palette.isEmpty()) return ledOrange
  val safe = ((index % palette.size) + palette.size) % palette.size
  return palette[safe]
}

/**
 * Thin recessed bar above a multi-take clip grid: one keycap per take number (tap to solo
 * filter that take, tap again to resume cycling all enabled takes), a current-take readout,
 * and a compact rocker that toggles the displayed take for every level.
 */
@Composable
fun MultiTakeBar(
  pack: VoicePack,
  disabledTakesByLevel: Map<Int, Set<String>>,
  soloTakeId: String?,
  activePlayback: ActiveVoicePlayback?,
  lastPlayedTakeId: String?,
  onSelectSoloTake: (String) -> Unit,
  onToggleWholeTake: (String, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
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
  val currentColor =
    if (currentTakeIndex >= 0) t.takeColorAt(currentTakeIndex) else t.ledOrange
  val currentEnabled =
    currentTake != null && pack.isTakeEnabledAnywhere(currentTake.id, disabledTakesByLevel)
  val currentTitle =
    currentTake?.let { take ->
      take.label.ifBlank { stringResource(R.string.voices_pack_take_number, currentTakeIndex + 1) }
    } ?: stringResource(R.string.voices_pack_takes_cycle_all)
  val currentSub = currentTake?.sub.orEmpty()

  TactileWell(
    cornerRadius = 9.dp,
    contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        takes.forEachIndexed { index, take ->
          val number = index + 1
          val title =
            take.label.ifBlank { stringResource(R.string.voices_pack_take_number, number) }
          val enabledAnywhere = pack.isTakeEnabledAnywhere(take.id, disabledTakesByLevel)
          TakeBarButton(
            number = number,
            color = t.takeColorAt(index),
            selected = soloTakeId == take.id,
            off = !enabledAnywhere && soloTakeId != take.id,
            contentDescription = stringResource(R.string.voices_pack_takes_solo_cd, number, title),
            onClick = { onSelectSoloTake(take.id) },
            modifier = Modifier.weight(1f).testTag("take_bar_${pack.id}_${take.id}"),
          )
        }
      }
      Row(
        modifier = Modifier.padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.width(88.dp).heightIn(min = 30.dp),
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = currentTitle,
            style =
              TextStyle(
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                lineHeight = 12.sp,
                letterSpacing = 0.2.sp,
              ),
            color =
              when {
                currentTake == null -> t.inkPrimary
                !currentEnabled -> t.inkMuted
                soloTakeId != null -> lerp(t.inkPrimary, currentColor, 0.55f)
                else -> t.inkPrimary
              },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (currentSub.isNotBlank()) {
            Text(
              text = currentSub,
              style =
                TextStyle(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Medium,
                  fontSize = 9.sp,
                  lineHeight = 11.sp,
                  letterSpacing = 0.3.sp,
                ),
              color = t.inkMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.width(4.dp))
        if (currentTake != null) {
          TakeRockerSwitch(
            checked = currentEnabled,
            color = currentColor,
            contentDescription =
              stringResource(R.string.voices_pack_take_whole_toggle_cd, currentTakeIndex + 1),
            onCheckedChange = { checked -> onToggleWholeTake(currentTake.id, checked) },
            modifier = Modifier.testTag("take_whole_toggle_${pack.id}_${currentTake.id}"),
          )
        } else {
          Spacer(modifier = Modifier.size(width = 38.dp, height = 24.dp))
        }
      }
    }
  }
}

@Composable
private fun TakeBarButton(
  number: Int,
  color: Color,
  selected: Boolean,
  off: Boolean,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(7.dp)
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val lipHeight = if (selected || pressed) 1.dp else 2.5.dp
  val faceOffset = if (pressed && !selected) 1.dp else if (selected) 1.dp else 0.dp
  val topColor = t.keycapTop
  val bottomColor = if (selected) lerp(t.keycapBottom, color, 0.3f) else t.keycapBottom
  val borderColor =
    if (selected) lerp(t.keycapBorder, color, 0.8f) else t.keycapBorder
  val lipColor = if (selected) lerp(t.keycapLip, color, 0.5f) else t.keycapLip
  val textColor =
    when {
      off -> t.inkMuted
      selected -> t.inkPrimary
      else -> lerp(t.inkPrimary, color, 0.62f)
    }
  val glowShadow =
    if (selected) color.copy(alpha = 0.5f) else t.panelDropShadow

  Box(
    modifier =
      modifier
        .height(30.dp)
        .alpha(if (off) 0.38f else 1f)
        .shadow(
          elevation = if (selected) 4.dp else 1.dp,
          shape = shape,
          clip = false,
          ambientColor = glowShadow,
          spotColor = glowShadow,
        ),
  ) {
    Box(modifier = Modifier.matchParentSize().background(lipColor, shape))
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(30.dp - lipHeight)
          .offset(y = faceOffset)
          .clip(shape)
          .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
          .border(1.dp, borderColor, shape)
          .clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClick = onClick,
          )
          .semantics { this.contentDescription = contentDescription },
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = number.toString(),
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.5.sp,
            fontFeatureSettings = "tnum",
          ),
        color = textColor,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun TakeRockerSwitch(
  checked: Boolean,
  color: Color,
  contentDescription: String,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  val trackShape = RoundedCornerShape(11.dp)
  val thumbShape = RoundedCornerShape(8.dp)
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val thumbOffset by
    animateDpAsState(
      targetValue = if (checked) 16.dp else 0.dp,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
      label = "take_rocker_thumb",
    )
  val trackFill by
    animateColorAsState(
      targetValue = if (checked) lerp(t.wellFill, color, 0.58f) else t.wellFill,
      label = "take_rocker_fill",
    )
  val trackBorder by
    animateColorAsState(
      targetValue = if (checked) lerp(t.wellBorder, color, 0.65f) else t.wellBorder,
      label = "take_rocker_border",
    )
  val ledColor by
    animateColorAsState(
      targetValue = if (checked) color else t.ledOff,
      label = "take_rocker_led",
    )

  Box(
    modifier =
      modifier
        .size(width = 38.dp, height = 24.dp)
        .toggleable(
          value = checked,
          interactionSource = interactionSource,
          indication = null,
          role = Role.Switch,
          onValueChange = onCheckedChange,
        )
        .semantics { this.contentDescription = contentDescription },
    contentAlignment = Alignment.CenterStart,
  ) {
    Box(
      modifier =
        Modifier.size(width = 38.dp, height = 22.dp)
          .clip(trackShape)
          .background(trackFill)
          .drawBehind {
            drawRect(
              brush =
                Brush.verticalGradient(
                  colors = listOf(t.wellInnerShadow, Color.Transparent),
                  startY = 0f,
                  endY = 8f,
                ),
              size = Size(size.width, 8f),
            )
            drawLine(
              color = t.wellBottomHighlight,
              start = Offset(4f, size.height - 1f),
              end = Offset(size.width - 4f, size.height - 1f),
              strokeWidth = 1.5f,
            )
          }
          .border(1.dp, trackBorder, trackShape)
          .padding(3.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      Box(
        modifier =
          Modifier.offset(x = thumbOffset, y = if (pressed) 1.dp else 0.dp)
            .size(width = 16.dp, height = 16.dp)
            .shadow(2.dp, thumbShape, false, t.panelDropShadow, t.panelDropShadow)
            .clip(thumbShape)
            .background(Brush.verticalGradient(listOf(t.keycapTop, t.keycapBottom)))
            .border(
              width = 1.dp,
              color = if (checked) lerp(t.keycapBorder, color, 0.4f) else t.keycapBorder,
              shape = thumbShape,
            ),
        contentAlignment = Alignment.Center,
      ) {
        LedIndicator(
          color = ledColor,
          glowColor = if (checked) color.copy(alpha = 0.55f) else Color.Transparent,
          size = 6.dp,
        )
      }
    }
  }
}

/**
 * One tiny glowing dot per take inside a multi-take step button. Disabled takes dim, a solo
 * take glows stronger while others mute, and the currently playing take pulses.
 */
@Composable
fun TakeIndicatorDots(
  takes: List<VoicePackTake>,
  disabledTakeIds: Set<String>,
  activeTakeId: String?,
  soloTakeId: String?,
  modifier: Modifier = Modifier,
) {
  if (takes.isEmpty()) return
  val t = VoltChimeTheme.tactile
  val hasActive = activeTakeId != null && activeTakeId !in disabledTakeIds && takes.any { it.id == activeTakeId }
  val pulse =
    if (hasActive) {
      val transition = rememberInfiniteTransition(label = "take_dot_pulse")
      transition
        .animateFloat(
          initialValue = 0f,
          targetValue = 1f,
          animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
          label = "take_dot_pulse_value",
        )
        .value
    } else {
      0f
    }

  BoxWithConstraints(
    modifier =
      modifier.fillMaxWidth().padding(horizontal = 5.dp).padding(top = 4.dp).height(6.dp),
  ) {
    val gap = 2.dp
    val columnWidth = ((maxWidth - gap * (takes.size - 1)) / takes.size).coerceAtLeast(1.dp)
    val dotSize = columnWidth.coerceAtMost(5.dp)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(gap),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      takes.forEachIndexed { index, take ->
        val off = take.id in disabledTakeIds
        Box(
          modifier = Modifier.width(columnWidth).height(6.dp),
          contentAlignment = Alignment.Center,
        ) {
          TakeDot(
            color = t.takeColorAt(index),
            off = off,
            active = activeTakeId == take.id && !off,
            solo = soloTakeId == take.id && !off,
            muted = soloTakeId != null && soloTakeId != take.id,
            size = dotSize,
            pulse = pulse,
          )
        }
      }
    }
  }
}

@Composable
private fun TakeDot(
  color: Color,
  off: Boolean,
  active: Boolean,
  solo: Boolean,
  muted: Boolean,
  size: Dp,
  pulse: Float,
) {
  val t = VoltChimeTheme.tactile
  val scale =
    when {
      off || muted -> 1f
      active -> 1.8f
      else -> 1f
    }
  val alpha =
    when {
      off -> 0.3f
      muted -> 0.2f
      else -> 1f
    }
  val glowAlpha =
    when {
      off || muted -> 0f
      active -> 0.9f
      solo -> 0.85f
      else -> 0.65f
    }
  val glowScale =
    when {
      active -> 2.4f
      solo -> 2f
      else -> 1.5f
    }
  val fill =
    when {
      off -> t.ledOff
      active -> lerp(color, Color.White, 0.35f * pulse)
      else -> color
    }

  Box(
    modifier =
      Modifier.size(size)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
          this.alpha = alpha
        }
        .drawBehind {
          val radius = this.size.minDimension / 2f
          val center = this.center
          if (glowAlpha > 0f) {
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors = listOf(color.copy(alpha = glowAlpha * 0.55f), Color.Transparent),
                  center = center,
                  radius = radius * glowScale,
                ),
              radius = radius * glowScale,
              center = center,
            )
          }
          drawCircle(color = fill, radius = radius, center = center)
        }
  )
}

/** Tiny color-coded bricks under a take tile label. */
@Composable
fun TakeBricks(
  color: Color,
  enabled: Boolean,
  modifier: Modifier = Modifier,
  count: Int = 5,
) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(1.dp)
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(1.5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(count) { index ->
      val brickColor =
        if (enabled) {
          val opacity =
            when (index % 3) {
              1 -> 0.62f
              2 -> 0.84f
              else -> 1f
            }
          color.copy(alpha = opacity)
        } else {
          t.ledOff.copy(alpha = 0.3f)
        }
      Box(
        modifier =
          Modifier.width(6.dp)
            .height(3.5.dp)
            .drawBehind {
              if (enabled) {
                drawRoundRect(
                  color = color.copy(alpha = 0.4f),
                  topLeft = Offset(-1.dp.toPx(), -1.dp.toPx()),
                  size = Size(size.width + 2.dp.toPx(), size.height + 2.dp.toPx()),
                  cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
              }
            }
            .clip(shape)
            .background(brickColor)
      )
    }
  }
}
