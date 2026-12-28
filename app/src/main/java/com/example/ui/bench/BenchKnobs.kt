package com.example.ui.bench

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
@Composable
fun BenchPot(
  value: Float,
  onValueChange: (Float) -> Unit,
  valueRange: ClosedFloatingPointRange<Float>,
  contentDescription: String,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  val c = BenchTheme.colors
  val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
  val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
  val angle by animateFloatAsState(targetValue = -135f + 270f * fraction, label = "bench_pot_angle")
  val shape = RoundedCornerShape(50)
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(84.dp)
        .semantics {
          this.contentDescription = contentDescription
          progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
          setProgress { target ->
            onValueChange(target.coerceIn(valueRange.start, valueRange.endInclusive))
            true
          }
        }
        .pointerInput(valueRange, enabled) {
          if (!enabled) return@pointerInput
          detectDragGestures { change, drag ->
            change.consume()
            val delta = -(drag.y / 220f) * span + (drag.x / 400f) * span
            onValueChange((value + delta).coerceIn(valueRange.start, valueRange.endInclusive))
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val r = size.minDimension / 2f
      val center = center
      // Tick ring
      for (i in 0..10) {
        val a = Math.toRadians((-135f + i * 27f).toDouble())
        val inner = r * 0.82f
        val outer = r * 0.96f
        drawLine(
          color = if (i == 0 || i == 10) c.ledOrange else c.silkDim,
          start = Offset(center.x + inner * kotlin.math.sin(a).toFloat(), center.y - inner * kotlin.math.cos(a).toFloat()),
          end = Offset(center.x + outer * kotlin.math.sin(a).toFloat(), center.y - outer * kotlin.math.cos(a).toFloat()),
          strokeWidth = if (i == 0 || i == 10) 2.2f else 1.4f,
        )
      }
      // Knob body with knurled rim
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(c.keyTop, c.keyMid, c.keyBot),
            center = Offset(center.x - r * 0.28f, center.y - r * 0.32f),
            radius = r * 1.2f,
          ),
        radius = r * 0.68f,
        center = center,
      )
      drawCircle(
        color = c.keySkirt,
        radius = r * 0.68f,
        center = center,
        style = Stroke(width = r * 0.08f),
      )
      drawCircle(color = c.keyBorder, radius = r * 0.58f, center = center, style = Stroke(width = 1.4f))
      rotate(angle, pivot = center) {
        drawLine(
          color = c.accentHi,
          start = Offset(center.x, center.y - r * 0.18f),
          end = Offset(center.x, center.y - r * 0.56f),
          strokeWidth = r * 0.11f,
        )
      }
      // Specular gloss
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(center.x - r * 0.25f, center.y - r * 0.3f),
            radius = r * 0.45f,
          ),
          radius = r * 0.45f,
          center = Offset(center.x - r * 0.25f, center.y - r * 0.3f),
        )
    }
  }
}

/**
 * Detent rotary selector for the 10%/20% announcement interval. Tapping cycles the detent.
 */
@Composable
fun BenchIntervalKnob(
  intervalPercent: Int,
  onCycle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  val angle by
    animateFloatAsState(
      targetValue = if (intervalPercent == 20) 38f else -38f,
      animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
      label = "bench_interval_knob",
    )
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(96.dp)
        .clip(RoundedCornerShape(50))
        .clickable(role = Role.Button, onClick = onCycle),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val r = size.minDimension / 2f
      val center = center
      // Scale arc + detent ticks at -38 / +38 degrees
      drawArc(
        color = Color.Black.copy(alpha = 0.5f),
        startAngle = 218f,
        sweepAngle = 104f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.86f, center.y - r * 0.86f),
        size = Size(r * 1.72f, r * 1.72f),
        style = Stroke(width = 2f),
      )
      listOf(-38f, 38f).forEach { deg ->
        val a = Math.toRadians((deg - 90f).toDouble())
        drawLine(
          color = c.silk,
          start = Offset(center.x + r * 0.74f * kotlin.math.cos(a).toFloat(), center.y + r * 0.74f * kotlin.math.sin(a).toFloat()),
          end = Offset(center.x + r * 0.9f * kotlin.math.cos(a).toFloat(), center.y + r * 0.9f * kotlin.math.sin(a).toFloat()),
          strokeWidth = 2.4f,
        )
      }
      // Knurled knob
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(c.keyTop, c.keyMid, c.keyBot),
            center = Offset(center.x - r * 0.3f, center.y - r * 0.34f),
            radius = r * 1.25f,
          ),
        radius = r * 0.64f,
        center = center,
      )
      drawCircle(color = c.keySkirt, radius = r * 0.64f, center = center, style = Stroke(width = r * 0.1f))
      drawCircle(color = c.keyBorder, radius = r * 0.52f, center = center, style = Stroke(width = 1.4f))
      rotate(angle, pivot = center) {
        drawLine(
          color = c.silkStrong,
          start = Offset(center.x, center.y - r * 0.16f),
          end = Offset(center.x, center.y - r * 0.52f),
          strokeWidth = r * 0.1f,
        )
      }
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.2f), Color.Transparent),
            center = Offset(center.x - r * 0.24f, center.y - r * 0.28f),
            radius = r * 0.42f,
          ),
          radius = r * 0.42f,
          center = Offset(center.x - r * 0.24f, center.y - r * 0.28f),
        )
    }
  }
}

/**
 * Recessed two-position rocker for multi-take packs (I / O).
 */
@Composable
fun BenchRockerSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val fill by
    animateColorAsState(
      targetValue = if (checked) c.accent.copy(alpha = 0.55f) else c.wellBg,
      label = "bench_rocker_fill",
    )
  val lamp = if (checked) c.ledOrange else c.ledOff
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(width = 44.dp, height = 34.dp)
        .semantics { this.contentDescription = contentDescription }
        .toggleable(
          value = checked,
          interactionSource = interaction,
          indication = null,
          role = Role.Switch,
          onValueChange = onCheckedChange,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.size(width = 42.dp, height = 26.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(fill)
          .border(1.dp, c.plateBorder, RoundedCornerShape(6.dp))
          .padding(3.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "I",
          style = TextStyle(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp),
          color = if (checked) c.silkStrong else c.silkDim,
        )
        BenchLed(color = lamp, lit = checked, size = 6.dp)
        Text(
          text = "O",
          style = TextStyle(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp),
          color = if (!checked) c.silkStrong else c.silkDim,
        )
      }
      if (pressed) {
        Box(
          modifier =
            Modifier.matchParentSize()
              .clip(RoundedCornerShape(6.dp))
              .background(Color.Black.copy(alpha = 0.14f))
        )
      }
    }
  }
}
