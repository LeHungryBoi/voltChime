package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.ActiveVoicePlayback
import com.example.domain.STANDARD_BATTERY_STEPS
import com.example.domain.VoicePack
import com.example.domain.VoicePackTake
import com.example.ui.components.TactileBadge
import com.example.ui.components.TactileButton
import com.example.ui.components.TactileButtonVariant
import com.example.ui.components.TactileDivider
import com.example.ui.components.TactilePanel
import com.example.ui.components.TactileSectionHeader
import com.example.ui.components.TactileWell
import com.example.ui.components.TakeBricks
import com.example.ui.components.takeColorAt
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.VoltChimeTheme
import kotlinx.coroutines.launch

@Composable
fun VoicePackTakeEditorDialog(
  pack: VoicePack,
  disabledTakesByLevel: Map<Int, Set<String>>,
  activePlayback: ActiveVoicePlayback?,
  onToggleTakePreview: (Int, String) -> Unit,
  onToggleTake: (Int, String, Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val t = VoltChimeTheme.tactile
  val configuration = LocalConfiguration.current
  val bodyHeight = (configuration.screenHeightDp.dp * 0.52f).coerceIn(220.dp, 460.dp)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      TactilePanel(
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth().widthIn(max = 384.dp),
      ) {
        TactileSectionHeader(
        title = stringResource(R.string.voices_pack_takes_editor_title),
        ledColor = t.ledOrange,
        trailing = {
          TactileBadge(
            text = stringResource(R.string.voices_pack_takes_badge, pack.takes.size),
            backgroundColor = t.wellFillSoft,
            borderColor = t.wellBorder,
            textColor = t.inkPrimary,
          )
        },
      )
      Spacer(modifier = Modifier.height(5.dp))
      Text(
        text = pack.name,
        style = MaterialTheme.typography.titleMedium,
        color = t.inkPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(10.dp))

      val listState = rememberLazyListState()
      var activeLevel by remember(pack.id) { mutableIntStateOf(STANDARD_BATTERY_STEPS.first()) }
      var pulseLevel by remember(pack.id) { mutableStateOf<Int?>(null) }
      var pulseToken by remember(pack.id) { mutableIntStateOf(0) }
      var programmaticScroll by remember(pack.id) { mutableStateOf(false) }
      val scope = rememberCoroutineScope()

      LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
          if (!programmaticScroll) {
            activeLevel = STANDARD_BATTERY_STEPS.getOrElse(index) { STANDARD_BATTERY_STEPS.last() }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().height(bodyHeight),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Column(
          modifier = Modifier.width(38.dp).fillMaxHeight(),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          STANDARD_BATTERY_STEPS.forEachIndexed { index, level ->
            LevelIndexButton(
              level = level,
              active = activeLevel == level,
              onClick = {
                activeLevel = level
                pulseLevel = level
                pulseToken++
                programmaticScroll = true
                scope.launch {
                  listState.animateScrollToItem(index)
                  programmaticScroll = false
                }
              },
              modifier = Modifier.weight(1f).fillMaxWidth().testTag("take_level_index_$level"),
            )
          }
        }
        LazyColumn(
          state = listState,
          modifier = Modifier.weight(1f).fillMaxHeight(),
          verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          itemsIndexed(STANDARD_BATTERY_STEPS, key = { _, level -> level }) { _, level ->
            TakeLevelBox(
              pack = pack,
              level = level,
              disabledTakeIds = disabledTakesByLevel[level].orEmpty(),
              activeTakeId =
                activePlayback
                  ?.takeIf { it.packId == pack.id && it.level == level }
                  ?.takeId,
              pulseLevel = pulseLevel,
              pulseToken = pulseToken,
              onToggleTakePreview = onToggleTakePreview,
              onToggleTake = onToggleTake,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      TactileDivider(modifier = Modifier.padding(bottom = 10.dp))
        TactileButton(
          text = stringResource(R.string.guide_close),
          onClick = onDismiss,
          variant = TactileButtonVariant.SECONDARY,
          modifier = Modifier.fillMaxWidth().testTag("close_take_editor_button"),
        )
      }
    }
  }
}

@Composable
private fun LevelIndexButton(
  level: Int,
  active: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(8.dp)
  val jumpDescription = stringResource(R.string.voices_pack_takes_jump_cd, level)
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val shadowColor = if (active) t.ledOrange.copy(alpha = 0.45f) else Color.Transparent
  Box(
    modifier =
      modifier
        .graphicsLayer {
          val s = if (pressed) 0.96f else 1f
          scaleX = s
          scaleY = s
        }
        .shadow(
          elevation = if (active) 3.dp else 0.dp,
          shape = shape,
          clip = false,
          ambientColor = shadowColor,
          spotColor = shadowColor,
        )
        .clip(shape)
        .background(
          if (active) Brush.verticalGradient(listOf(t.keycapTop, t.keycapBottom))
          else Brush.verticalGradient(listOf(t.wellFillSoft, t.wellFill))
        )
        .border(1.dp, if (active) t.keycapBorder else t.wellBorder, shape)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          role = Role.Button,
          onClick = onClick,
        )
        .semantics { contentDescription = jumpDescription },
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = "$level%",
      style =
        TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp,
          lineHeight = 12.sp,
          letterSpacing = (-0.2).sp,
          fontFeatureSettings = "tnum",
        ),
      color = if (active) t.inkPrimary else t.inkSecondary,
      maxLines = 1,
    )
  }
}

@Composable
private fun TakeLevelBox(
  pack: VoicePack,
  level: Int,
  disabledTakeIds: Set<String>,
  activeTakeId: String?,
  pulseLevel: Int?,
  pulseToken: Int,
  onToggleTakePreview: (Int, String) -> Unit,
  onToggleTake: (Int, String, Boolean) -> Unit,
) {
  val t = VoltChimeTheme.tactile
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

  Box(
    modifier =
      Modifier.fillMaxWidth().drawBehind {
        val v = pulse.value
        if (v > 0.01f) {
          val radius = 10.dp.toPx()
          val outer = 4.dp.toPx()
          drawRoundRect(
            color = t.ledOrange.copy(alpha = 0.35f * v),
            topLeft = Offset(-outer, -outer),
            size = Size(size.width + outer * 2f, size.height + outer * 2f),
            cornerRadius = CornerRadius(radius + outer, radius + outer),
            style = Stroke(width = 2.dp.toPx()),
          )
          drawRoundRect(
            color = t.ledOrange.copy(alpha = 0.75f * v),
            topLeft = Offset(-1.dp.toPx(), -1.dp.toPx()),
            size = Size(size.width + 2.dp.toPx(), size.height + 2.dp.toPx()),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 2.dp.toPx()),
          )
        }
      }
  ) {
    TactileWell(
      softFill = true,
      cornerRadius = 10.dp,
      contentPadding = PaddingValues(start = 8.dp, end = 6.dp, top = 5.dp, bottom = 7.dp),
      modifier = Modifier.fillMaxWidth().testTag("take_level_box_${pack.id}_$level"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "$level%",
          style =
            TextStyle(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              lineHeight = 15.sp,
              letterSpacing = 0.8.sp,
              fontFeatureSettings = "tnum",
            ),
          color = t.inkPrimary,
        )
        if (availableTakes.isEmpty()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.voices_pack_takes_none_on),
            style = MaterialTheme.typography.bodySmall,
            color = t.inkMuted,
          )
        } else {
          Spacer(modifier = Modifier.height(4.dp))
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            availableTakes.chunked(3).forEach { rowTakes ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                rowTakes.forEach { (takeIndex, take) ->
                  val enabled = take.id !in disabledTakeIds
                  TakeTile(
                    packId = pack.id,
                    level = level,
                    takeNumber = takeIndex + 1,
                    take = take,
                    color = t.takeColorAt(takeIndex),
                    enabled = enabled,
                    playing = activeTakeId == take.id,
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
}

@Composable
private fun TakeTile(
  packId: String,
  level: Int,
  takeNumber: Int,
  take: VoicePackTake,
  color: Color,
  enabled: Boolean,
  playing: Boolean,
  onToggleEnabled: () -> Unit,
  onTogglePlay: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(12.dp)
  val textAlpha = if (enabled) 1f else 0.4f
  Column(
    modifier =
      modifier
        .testTag("take_tile_${packId}_${level}_${take.id}")
        .clip(shape)
        .background(t.wellFill.copy(alpha = 0.8f))
        .border(1.dp, t.wellBorder, shape)
        .padding(start = 4.dp, end = 4.dp, top = 5.dp, bottom = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    BoxWithConstraints(
      modifier = Modifier.fillMaxWidth(),
      contentAlignment = Alignment.Center,
    ) {
      val gap = 4.dp
      val idealNumberWidth = 42.dp
      val idealPlayWidth = 38.dp
      val idealRowWidth = idealNumberWidth + gap + idealPlayWidth
      val scale =
        if (maxWidth < idealRowWidth) {
          ((maxWidth - gap) / (idealNumberWidth + idealPlayWidth)).coerceAtLeast(0.6f)
        } else {
          1f
        }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap),
      ) {
        TakeNumberButton(
          number = takeNumber,
          color = color,
          on = enabled,
          width = idealNumberWidth * scale,
          contentDescription = stringResource(R.string.voices_pack_take_switch_cd, takeNumber),
          onClick = onToggleEnabled,
          modifier = Modifier.testTag("take_switch_${packId}_${level}_${take.id}"),
        )
        TakePlayButton(
          color = color,
          latched = playing,
          width = idealPlayWidth * scale,
          contentDescription = stringResource(R.string.voices_pack_take_play_cd, takeNumber),
          onClick = onTogglePlay,
          modifier = Modifier.testTag("take_play_${packId}_${level}_${take.id}"),
        )
      }
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = take.label.ifBlank { stringResource(R.string.voices_pack_take_number, takeNumber) },
      style =
        TextStyle(
          fontFamily = SpaceGroteskFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 12.5.sp,
          lineHeight = 14.sp,
          letterSpacing = 0.1.sp,
        ),
      color = t.inkPrimary,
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
            fontSize = 9.sp,
            lineHeight = 11.sp,
            letterSpacing = 0.2.sp,
          ),
        color = t.inkMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 1.dp).alpha(textAlpha),
      )
    }
    TakeBricks(
      color = color,
      enabled = enabled,
      modifier = Modifier.padding(top = 5.dp),
    )
  }
}

@Composable
private fun TakeNumberButton(
  number: Int,
  color: Color,
  on: Boolean,
  width: Dp,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(10.dp)
  val height = 45.dp
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val offset by
    animateDpAsState(
      targetValue = if (pressed || on) 2.dp else 0.dp,
      animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow),
      label = "take_number_offset",
    )
  val topColor = t.keycapTop
  val bottomColor = if (on) lerp(t.keycapBottom, color, 0.28f) else t.keycapBottom
  val borderColor = if (on) lerp(t.keycapBorder, color, 0.8f) else t.keycapBorder
  val lipColor = if (on) lerp(t.keycapLip, color, 0.55f) else t.keycapLip
  val shadowColor = if (on) color.copy(alpha = 0.48f) else t.panelDropShadow
  val textColor = if (on) lerp(t.inkPrimary, color, 0.40f) else t.inkPrimary

  Box(
    modifier =
      modifier
        .width(width)
        .height(height)
        .shadow(
          elevation = if (on) 5.dp else 2.dp,
          shape = shape,
          clip = false,
          ambientColor = shadowColor,
          spotColor = shadowColor,
        )
  ) {
    Box(modifier = Modifier.matchParentSize().background(lipColor, shape))
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(height - 3.dp)
          .offset(y = offset)
          .clip(shape)
          .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
          .border(1.dp, borderColor, shape)
          .toggleable(
            value = on,
            interactionSource = interactionSource,
            indication = null,
            role = Role.Switch,
            onValueChange = { onClick() },
          )
          .semantics { this.contentDescription = contentDescription },
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = number.toString().padStart(2, '0'),
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 18.sp,
            letterSpacing = (-0.4).sp,
            fontFeatureSettings = "tnum",
            shadow =
              if (on) Shadow(color = color.copy(alpha = 0.65f), offset = Offset.Zero, blurRadius = 9f)
              else null,
          ),
        color = textColor.copy(alpha = if (on) 1f else 0.45f),
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun TakePlayButton(
  color: Color,
  latched: Boolean,
  width: Dp,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(9.dp)
  val height = 41.dp
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val offset by
    animateDpAsState(
      targetValue = if (pressed || latched) 2.5.dp else 0.dp,
      animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
      label = "take_play_offset",
    )
  val borderColor = if (latched) lerp(t.keycapBorder, color, 0.75f) else t.keycapBorder
  val lipColor = if (latched) lerp(t.keycapLip, color, 0.45f) else t.keycapLip
  val shadowColor = if (latched) color.copy(alpha = 0.55f) else t.panelDropShadow

  Box(
    modifier =
      modifier
        .width(width)
        .height(height)
        .shadow(
          elevation = if (latched) 5.dp else 2.dp,
          shape = shape,
          clip = false,
          ambientColor = shadowColor,
          spotColor = shadowColor,
        )
  ) {
    Box(modifier = Modifier.matchParentSize().background(lipColor, shape))
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(height - 3.dp)
          .offset(y = offset)
          .clip(shape)
          .background(Brush.verticalGradient(listOf(t.keycapTop, t.keycapBottom)))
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
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Filled.PlayArrow,
          contentDescription = null,
          tint = t.inkPrimary.copy(alpha = if (latched) 0f else 0.55f),
          modifier =
            Modifier.size(17.dp).graphicsLayer {
              rotationZ = if (latched) -35f else 0f
              val s = if (latched) 0.5f else 1f
              scaleX = s
              scaleY = s
            },
        )
        Icon(
          imageVector = Icons.Filled.Pause,
          contentDescription = null,
          tint = t.inkPrimary.copy(alpha = if (latched) 0.82f else 0f),
          modifier =
            Modifier.size(17.dp).graphicsLayer {
              rotationZ = if (latched) 0f else 35f
              val s = if (latched) 1f else 0.5f
              scaleX = s
              scaleY = s
            },
        )
      }
    }
  }
}
