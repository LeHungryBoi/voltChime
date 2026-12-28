package com.example.ui.bench

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

enum class BenchKeycapVariant { NORMAL, ACCENT, DANGER }

/**
 * MS-style bat toggle: recessed slot, hex-nut pivot and a metal lever that swings between
 * its two detents. Reserves a 48dp touch target.
 */
@Composable
fun BenchBatSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  val c = BenchTheme.colors
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val angle by
    animateFloatAsState(
      targetValue = if (checked) -26f else 26f,
      animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
      label = "bench_bat_lever",
    )
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(width = 44.dp, height = 48.dp)
        .alpha(if (enabled) 1f else 0.5f)
        .toggleable(
          value = checked,
          interactionSource = interaction,
          indication = null,
          enabled = enabled,
          role = Role.Switch,
          onValueChange = onCheckedChange,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val slotW = w * 0.44f
      val slotH = h * 0.86f
      val slotLeft = (w - slotW) / 2f
      val slotTop = (h - slotH) / 2f
      // Recessed mounting slot
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF0E0F0D), Color(0xFF1E1F1C))),
        topLeft = Offset(slotLeft, slotTop),
        size = Size(slotW, slotH),
        cornerRadius = CornerRadius(slotW * 0.45f, slotW * 0.45f),
      )
      drawRoundRect(
        color = c.plateTopHi,
        topLeft = Offset(slotLeft, slotTop),
        size = Size(slotW, slotH),
        cornerRadius = CornerRadius(slotW * 0.45f, slotW * 0.45f),
        style = Stroke(width = 1.2f),
      )
      // Threaded bushing
      val pivot = Offset(w / 2f, h * 0.58f)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0xFFB5B6AF), Color(0xFF676862), Color(0xFF262724)),
            center = Offset(pivot.x - 2f, pivot.y - 2f),
            radius = w * 0.2f,
          ),
        radius = w * 0.17f,
        center = pivot,
      )
      drawCircle(
        color = Color.Black.copy(alpha = 0.65f),
        radius = w * 0.17f,
        center = pivot,
        style = Stroke(width = 1.2f),
      )
      // Lever arm with 3D tilt
      val leverW = w * 0.15f
      val leverH = h * 0.38f
      rotate(degrees = angle, pivot = pivot) {
        val topLeft = Offset(pivot.x - leverW / 2f, pivot.y - leverH)
        drawRoundRect(
          brush =
            Brush.horizontalGradient(
              listOf(Color(0xFFE3E4DE), Color(0xFFB7B8B1), Color(0xFF6B6C66))
            ),
          topLeft = topLeft,
          size = Size(leverW, leverH),
          cornerRadius = CornerRadius(leverW * 0.5f, leverW * 0.5f),
        )
        drawCircle(
          color = Color(0xFFEDEEEA),
          radius = leverW * 0.52f,
          center = Offset(pivot.x, pivot.y - leverH),
        )
        drawCircle(
          color = Color.Black.copy(alpha = 0.3f),
          radius = leverW * 0.52f,
          center = Offset(pivot.x, pivot.y - leverH),
          style = Stroke(width = 1f),
        )
      }
      // Pivot cap
      drawCircle(color = Color(0xFF2A2B27), radius = w * 0.075f, center = pivot)
      drawCircle(color = c.plateTopHi, radius = w * 0.03f, center = Offset(pivot.x - 1f, pivot.y - 1f))
    }
  }
}

/**
 * Row of interlocking pushkeys (recessed track, latched key depressed with lit amber LED).
 */
@Composable
fun <T> BenchInterlockRow(
  options: List<Pair<T, String>>,
  selected: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
) {
  val c = BenchTheme.colors
  BenchWell(
    modifier = modifier.fillMaxWidth(),
    cornerRadius = 8.dp,
    contentPadding = PaddingValues(4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      options.forEach { (value, label) ->
        val latched = value == selected
        val shape = RoundedCornerShape(6.dp)
        Row(
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 46.dp)
              .then(
                if (latched) {
                  Modifier.clip(shape)
                    .background(
                      Brush.verticalGradient(
                        listOf(c.plateLo, c.plateMid.copy(alpha = 0.92f))
                      )
                    )
                    .border(1.dp, c.plateBorder, shape)
                } else {
                  Modifier.clip(shape)
                    .background(Brush.verticalGradient(listOf(c.keyMid, c.keyBot)))
                    .border(1.dp, c.keyBorder, shape)
                }
              )
              .clickable(role = Role.Button) { onSelect(value) }
              .padding(horizontal = 8.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          BenchLed(
            color = c.ledOrange,
            lit = latched,
            size = 7.dp,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = label,
            style =
              TextStyle(
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                lineHeight = 15.sp,
                letterSpacing = 0.2.sp,
              ),
            color = if (latched) c.silkStrong else c.silkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

/**
 * Raised PBT keycap with bottom bevel lip, animated press travel, and 48dp touch target.
 */
@Composable
fun BenchKeycapButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  variant: BenchKeycapVariant = BenchKeycapVariant.NORMAL,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  compact: Boolean = false,
) {
  val c = BenchTheme.colors
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val travel by
    animateDpAsState(
      targetValue = if (pressed && enabled) 2.5.dp else 0.dp,
      animationSpec = spring(stiffness = Spring.StiffnessHigh),
      label = "bench_key_travel",
    )
  val (top, bot, lip, border, ink) =
    when (variant) {
      BenchKeycapVariant.ACCENT ->
        KeycapPalette(c.accentHi, c.accentLo, c.accentSkirt, c.accentBorder, Color(0xFFFFF8F1))
      BenchKeycapVariant.DANGER ->
        KeycapPalette(Color(0xFFE05247), Color(0xFFC2372C), Color(0xFF5F140E), Color(0xFF8E241C), Color(0xFFFFF8F1))
      BenchKeycapVariant.NORMAL ->
        KeycapPalette(c.keyTop, c.keyBot, c.keySkirt, c.keyBorder, c.keyText)
    }
  val shape = RoundedCornerShape(7.dp)
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .heightIn(min = 48.dp)
        .alpha(if (enabled) 1f else 0.5f)
        .padding(vertical = 2.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 44.dp)
          .shadow(if (pressed && enabled) 1.dp else 3.dp, shape, false, c.plateBevelLo, c.plateBevelLo)
          .clip(shape)
          .background(lip)
          .border(1.dp, border, shape)
          .padding(bottom = 3.dp)
    ) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 41.dp)
            .offset(y = travel)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, c.keyMid, bot)))
            .border(1.dp, border, shape)
            .clickable(
              interactionSource = interaction,
              indication = null,
              enabled = enabled,
              role = Role.Button,
              onClick = onClick,
            )
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        if (icon != null) {
          androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
          text = text,
          style =
            TextStyle(
              fontFamily = SpaceGroteskFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              lineHeight = 15.sp,
              letterSpacing = 0.6.sp,
            ),
          color = ink,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

private data class KeycapPalette(
  val top: Color,
  val bottom: Color,
  val lip: Color,
  val border: Color,
  val ink: Color,
)
