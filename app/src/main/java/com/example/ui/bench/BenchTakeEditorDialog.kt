package com.example.ui.bench

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.ActiveVoicePlayback
import com.example.domain.STANDARD_BATTERY_STEPS
import com.example.domain.VoicePack
import com.example.domain.VoicePackTake
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TakeColors
import kotlinx.coroutines.launch

@Composable
fun BenchTakeEditorDialog(
  pack: VoicePack,
  disabledTakesByLevel: Map<Int, Set<String>>,
  activePlayback: ActiveVoicePlayback?,
  sound: BenchSoundPlayer,
  onToggleTakePreview: (Int, String) -> Unit,
  onToggleTake: (Int, String, Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val c = BenchTheme.colors
  val listState = rememberLazyListState()
  var pulseLevel by remember(pack.id) { mutableStateOf<Int?>(null) }
  var pulseToken by remember(pack.id) { mutableIntStateOf(0) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(c.scrim)
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 18.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      BenchPlate(
        contentPadding = PaddingValues(12.dp),
        cornerRadius = 12.dp,
        modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth().fillMaxHeight(),
      ) {
        BenchSilkHeader(
          title = stringResource(R.string.voices_pack_takes_editor_title),
          trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              BenchTag(text = stringResource(R.string.voices_pack_takes_badge, pack.takes.size))
              BenchLed(color = c.ledOrange, lit = true, size = 7.dp)
            }
          },
        )
        BenchLabel(text = pack.name, sizeSp = 14f, maxLines = 1)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth().weight(1f),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          BenchLevelIndexColumn(
            steps = STANDARD_BATTERY_STEPS,
            listState = listState,
            sound = sound,
            onJumpPulse = { level ->
              pulseLevel = level
              pulseToken++
            },
            modifier = Modifier.width(40.dp).fillMaxHeight(),
          )
          LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            itemsIndexed(STANDARD_BATTERY_STEPS, key = { _, level -> level }) { index, level ->
              BenchTakeLevelBox(
                pack = pack,
                level = level,
                levelIndex = index,
                disabledTakeIds = disabledTakesByLevel[level].orEmpty(),
                activeTakeId =
                  activePlayback
                    ?.takeIf { it.packId == pack.id && it.level == level }
                    ?.takeId,
                pulseLevel = pulseLevel,
                pulseToken = pulseToken,
                sound = sound,
                onToggleTakePreview = onToggleTakePreview,
                onToggleTake = onToggleTake,
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        BenchGroove(modifier = Modifier.padding(bottom = 8.dp))
        BenchKeycapButton(
          text = stringResource(R.string.guide_close).uppercase(),
          onClick = {
            sound.keyClick()
            onDismiss()
          },
          modifier = Modifier.fillMaxWidth().testTag("close_take_editor_button"),
        )
      }
    }
  }
}

@Composable
private fun BenchLevelIndexColumn(
  steps: List<Int>,
  listState: LazyListState,
  sound: BenchSoundPlayer,
  onJumpPulse: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeIndex by remember { mutableIntStateOf(0) }
  var programmaticScroll by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()
  LaunchedEffect(listState) {
    snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
      if (!programmaticScroll) activeIndex = index
    }
  }
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
    steps.forEachIndexed { index, level ->
      BenchLevelIndexKey(
        level = level,
        active = activeIndex == index,
        onClick = {
          activeIndex = index
          programmaticScroll = true
          sound.keyClick()
          onJumpPulse(level)
          scope.launch {
            try {
              listState.animateScrollToItem(index)
            } finally {
              programmaticScroll = false
            }
          }
        },
        modifier = Modifier.weight(1f).fillMaxWidth().testTag("take_level_index_$level"),
      )
    }
  }
}

@Composable
private fun BenchLevelIndexKey(
  level: Int,
  active: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  val shape = RoundedCornerShape(6.dp)
  val cd = stringResource(R.string.voices_pack_takes_jump_cd, level)
  Box(
    modifier =
      modifier
        .clip(shape)
        .background(
          if (active) Brush.verticalGradient(listOf(c.keyTop, c.keyBot))
          else Brush.verticalGradient(listOf(c.wellHi, c.wellBg))
        )
        .border(1.dp, if (active) c.accent.copy(alpha = 0.8f) else c.plateBorder, shape)
        .clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = cd },
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = "$level%",
      style =
        TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 9.5.sp,
          letterSpacing = (-0.2).sp,
          fontFeatureSettings = "tnum",
        ),
      color = if (active) c.silkStrong else c.silkMuted,
      maxLines = 1,
    )
  }
}
