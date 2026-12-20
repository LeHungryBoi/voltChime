package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VoltChimeTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TactileButtonVariant {
  PRIMARY,
  SECONDARY,
  DANGER,
}

/**
 * Full-bleed brushed warm aluminum/ceramic chassis backdrop shared across the entire app.
 */
@Composable
fun TactileChassisBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
  val t = VoltChimeTheme.tactile
  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(Brush.verticalGradient(listOf(t.chassisTop, t.chassisBottom)))
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_brushed_chassis_1797515066030),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize().alpha(if (t.isDark) 0.06f else 0.38f),
    )
    content()
  }
}

/**
 * Raised 3D beveled hardware panel with drop shadow, bottom thickness lip, subtle vertical
 * surface gradient, crisp outer border, and bright top-left specular inner highlight.
 */
@Composable
fun TactilePanel(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 14.dp,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  containerTop: Color? = null,
  containerBottom: Color? = null,
  borderColor: Color? = null,
  lipHeight: Dp = 3.dp,
  fillHeight: Boolean = false,
  content: @Composable ColumnScope.() -> Unit,
) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(cornerRadius)
  val topCol = containerTop ?: t.panelTop
  val botCol = containerBottom ?: t.panelBottom
  val border = borderColor ?: t.panelBorder

  Box(
    modifier =
      modifier
        .shadow(
          elevation = 6.dp,
          shape = shape,
          ambientColor = t.panelDropShadow,
          spotColor = t.panelDropShadow,
          clip = false,
        )
        .clip(shape)
        .background(t.panelLip)
        .padding(bottom = lipHeight)
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
          .clip(shape)
          .background(Brush.verticalGradient(listOf(topCol, botCol)))
          .drawBehind {
            val r = cornerRadius.toPx()
            // Top-left crisp inner specular highlight
            drawLine(
              color = t.panelHighlight,
              start = Offset(r * 0.45f, 1.5f),
              end = Offset(size.width - r * 0.45f, 1.5f),
              strokeWidth = 2f,
            )
            drawRoundRect(
              color = t.panelHighlight.copy(alpha = 0.45f),
              topLeft = Offset(1.5f, 1.5f),
              size = Size(size.width - 3f, size.height - 3f),
              cornerRadius = CornerRadius(r, r),
              style = Stroke(width = 1.5f),
            )
          }
          .border(width = 1.dp, color = border, shape = shape)
          .padding(contentPadding),
      content = content,
    )
  }
}

/**
 * Recessed 3D inset well (for LCD readouts, control tracks, code blocks, and activity logs).
 */
@Composable
fun TactileWell(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 10.dp,
  isLcd: Boolean = false,
  softFill: Boolean = false,
  fillTop: Color? = null,
  fillBottom: Color? = null,
  contentPadding: PaddingValues = PaddingValues(12.dp),
  content: @Composable BoxScope.() -> Unit,
) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(cornerRadius)
  val border = if (isLcd) t.lcdBorder else t.wellBorder

  Box(
    modifier =
      modifier
        .clip(shape)
        .background(
          when {
            fillTop != null && fillBottom != null ->
              Brush.verticalGradient(listOf(fillTop, fillBottom))
            isLcd -> Brush.verticalGradient(listOf(t.lcdTop, t.lcdBottom))
            softFill -> Brush.verticalGradient(listOf(t.wellFillSoft, t.wellFill))
            else -> Brush.verticalGradient(listOf(t.wellFill, t.wellFillSoft))
          }
        )
        .drawBehind {
          // Top inner inset shadow for recessed depth
          drawRect(
            brush =
              Brush.verticalGradient(
                colors = listOf(t.wellInnerShadow, Color.Transparent),
                startY = 0f,
                endY = 12f,
              ),
            size = Size(size.width, 12f),
          )
          // Left subtle inner shadow
          drawRect(
            brush =
              Brush.horizontalGradient(
                colors = listOf(t.wellInnerShadow.copy(alpha = 0.14f), Color.Transparent),
                startX = 0f,
                endX = 8f,
              ),
            size = Size(8f, size.height),
          )
          // Bottom bright bevel catch-light
          drawLine(
            color = t.wellBottomHighlight,
            start = Offset(4f, size.height - 1f),
            end = Offset(size.width - 4f, size.height - 1f),
            strokeWidth = 2f,
          )
        }
        .border(width = 1.dp, color = border, shape = shape)
        .padding(contentPadding),
    content = content,
  )
}

/**
 * Embossed 2dp horizontal groove separator (dark recessed line over bright catch-light).
 */
@Composable
fun TactileDivider(modifier: Modifier = Modifier) {
  val t = VoltChimeTheme.tactile
  Column(modifier = modifier.fillMaxWidth()) {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(t.grooveDark))
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(t.grooveLight))
  }
}

/**
 * Compact header row inside a panel with decorative recessed screw dot and uppercase label.
 */
@Composable
fun TactileSectionHeader(
  title: String,
  modifier: Modifier = Modifier,
  ledColor: Color? = null,
  trailing: (@Composable () -> Unit)? = null,
) {
  val t = VoltChimeTheme.tactile
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      if (ledColor != null) {
        LedIndicator(color = ledColor, glowColor = ledColor.copy(alpha = 0.35f), size = 8.dp)
      } else {
        // Tiny engraved hardware index dot
        Box(
          modifier =
            Modifier.size(6.dp)
              .clip(CircleShape)
              .background(t.wellBorder)
              .border(0.5.dp, t.panelHighlight, CircleShape)
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = t.inkSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (trailing != null) {
      Spacer(modifier = Modifier.width(8.dp))
      trailing()
    }
  }
}

/**
 * Physical through-hole LED (or SMD-style pip): dark bezel ring, colored glass dome shaded
 * from the top-left, a crisp specular hot spot, and an optional radial glow bloom when lit.
 * Never clickable — purely a read-out lamp.
 */
@Composable
fun LedIndicator(
  color: Color,
  modifier: Modifier = Modifier,
  glowColor: Color = Color.Transparent,
  size: Dp = 9.dp,
) {
  val ringColor = VoltChimeTheme.tactile.ledRing
  val highlight = VoltChimeTheme.tactile.inkOnAccent
  Canvas(modifier = modifier.size(size)) {
    val r = this.size.minDimension / 2f
    val c = center
    if (glowColor != Color.Transparent) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(glowColor, glowColor.copy(alpha = 0f)),
            center = c,
            radius = r,
          ),
        radius = r,
        center = c,
      )
    }
    // Bezel socket around the lens
    drawCircle(color = ringColor, radius = r * 0.8f)
    // Colored LED lens
    drawCircle(color = color, radius = r * 0.62f)
    // Glass dome shading: lit from top-left, darker rim bottom-right
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(highlight.copy(alpha = 0.6f), Color.Transparent),
          center = Offset(c.x - r * 0.22f, c.y - r * 0.24f),
          radius = r * 0.7f,
        ),
      radius = r * 0.62f,
      center = c,
    )
    drawCircle(
      color = Color.Black.copy(alpha = 0.2f),
      radius = r * 0.6f,
      center = c,
      style = Stroke(width = r * 0.1f),
    )
    // Specular hot spot
    drawCircle(
      color = highlight.copy(alpha = 0.85f),
      radius = r * 0.15f,
      center = Offset(c.x - r * 0.2f, c.y - r * 0.22f),
    )
  }
}

/**
 * Non-interactive status read-out: a glowing/unlit LED lamp followed by a printed label.
 * Only renders a bordered chip when explicit background/border colors are supplied, so an
 * indicator never masquerades as a tappable button.
 */
@Composable
fun TactileBadge(
  text: String,
  modifier: Modifier = Modifier,
  ledColor: Color? = null,
  backgroundColor: Color? = null,
  borderColor: Color? = null,
  textColor: Color? = null,
) {
  val t = VoltChimeTheme.tactile
  val boxed = backgroundColor != null || borderColor != null
  val shape = RoundedCornerShape(6.dp)
  val container =
    if (boxed) {
      Modifier
        .clip(shape)
        .background(backgroundColor ?: t.wellFillSoft)
        .border(1.dp, borderColor ?: t.wellBorder, shape)
        .padding(horizontal = 8.dp, vertical = 4.dp)
    } else {
      Modifier.padding(vertical = 2.dp)
    }
  Row(
    modifier = modifier.then(container),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (ledColor != null) {
      LedIndicator(
        color = ledColor,
        glowColor = if (ledColor != t.ledOff) ledColor.copy(alpha = 0.4f) else Color.Transparent,
        size = 8.dp,
      )
      Spacer(modifier = Modifier.width(6.dp))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = textColor ?: t.inkPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Pressable 3D tactile keycap button with animated press travel, bottom bevel lip,
 * Material ripple, and guaranteed 48dp minimum height.
 */
@Composable
fun TactileButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  variant: TactileButtonVariant = TactileButtonVariant.SECONDARY,
  leadingIcon: ImageVector? = null,
  enabled: Boolean = true,
  compact: Boolean = false,
) {
  val t = VoltChimeTheme.tactile
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val pressOffset by
    animateDpAsState(
      targetValue = if (pressed && enabled) 2.5.dp else 0.dp,
      animationSpec = spring(stiffness = Spring.StiffnessHigh),
      label = "keycap_press",
    )

  val (topCol, botCol, borderCol, lipCol, highlightCol, inkCol) =
    when (variant) {
      TactileButtonVariant.PRIMARY ->
        ButtonPalette(
          t.primaryTop,
          t.primaryBottom,
          t.primaryBorder,
          t.primaryLip,
          t.primaryHighlight,
          t.inkOnAccent,
        )
      TactileButtonVariant.DANGER ->
        ButtonPalette(
          t.dangerTop,
          t.dangerBottom,
          t.dangerBorder,
          t.dangerLip,
          t.primaryHighlight,
          t.inkOnAccent,
        )
      TactileButtonVariant.SECONDARY ->
        ButtonPalette(
          t.keycapTop,
          t.keycapBottom,
          t.keycapBorder,
          t.keycapLip,
          t.panelHighlight,
          t.inkPrimary,
        )
    }

  val shape = RoundedCornerShape(10.dp)
  val lipDepth = 3.dp
  val horizontalPad = if (compact) 12.dp else 16.dp

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .heightIn(min = 48.dp)
        .alpha(if (enabled) 1f else 0.52f)
        .padding(vertical = 2.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Base shadow / lip housing
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 44.dp)
          .shadow(if (pressed && enabled) 1.dp else 3.dp, shape, false, t.panelDropShadow, t.panelDropShadow)
          .clip(shape)
          .background(lipCol)
          .border(1.dp, borderCol, shape)
          .padding(bottom = lipDepth)
    ) {
      // Moving keycap top face
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 41.dp)
            .offset(y = pressOffset)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topCol, botCol)))
            .drawBehind {
              drawLine(
                color = highlightCol,
                start = Offset(8f, 1.5f),
                end = Offset(size.width - 8f, 1.5f),
                strokeWidth = 2f,
              )
            }
            .clickable(
              interactionSource = interactionSource,
              indication = ripple(),
              enabled = enabled,
              role = Role.Button,
              onClick = onClick,
            )
            .padding(horizontal = horizontalPad, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        if (leadingIcon != null) {
          Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            tint = inkCol,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
          text = text,
          style = MaterialTheme.typography.labelLarge,
          color = inkCol,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

private data class ButtonPalette(
  val top: Color,
  val bottom: Color,
  val border: Color,
  val lip: Color,
  val highlight: Color,
  val ink: Color,
)

/**
 * Physical sliding rocker switch sunk into a recessed slot: the exposed track lights up in
 * the active color as the thumb slides, and the chunky keycap thumb carries a drop shadow,
 * press travel, knurled grip grooves, and a glowing LED lens. Reserves a 48dp touch target.
 */
@Composable
fun TactileSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  activeLedColor: Color? = null,
) {
  val t = VoltChimeTheme.tactile
  val activeColor = activeLedColor ?: t.ledEmerald
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()

  val ledTarget = if (checked) activeColor else t.ledOff
  val ledColor by animateColorAsState(ledTarget, label = "switch_led")
  val thumbOffset by
    animateDpAsState(
      targetValue = if (checked) 24.dp else 0.dp,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
      label = "switch_thumb",
    )
  // Empty side of the slot changes color as the thumb slides: dark well when off, lit
  // active-color channel when on, so the moving thumb visibly uncovers the "ON" side.
  val trackFill by
    animateColorAsState(
      targetValue = if (checked) lerp(t.wellFill, activeColor, 0.58f) else t.wellFill,
      label = "switch_track_fill",
    )
  val trackBorder by
    animateColorAsState(
      targetValue = if (checked) lerp(t.wellBorder, activeColor, 0.65f) else t.wellBorder,
      label = "switch_track_border",
    )
  val thumbShadow by
    animateDpAsState(
      targetValue = if (pressed && enabled) 1.dp else 3.dp,
      label = "switch_thumb_shadow",
    )
  val thumbPressOffset by
    animateDpAsState(
      targetValue = if (pressed && enabled) 1.dp else 0.dp,
      label = "switch_thumb_press",
    )

  val trackShape = RoundedCornerShape(16.dp)
  val thumbShape = RoundedCornerShape(12.dp)

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(width = 56.dp, height = 48.dp)
        .alpha(if (enabled) 1f else 0.5f)
        .toggleable(
          value = checked,
          interactionSource = interactionSource,
          indication = null,
          enabled = enabled,
          role = Role.Switch,
          onValueChange = onCheckedChange,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.size(width = 56.dp, height = 32.dp)
          .clip(trackShape)
          .background(trackFill)
          .drawBehind {
            // Recessed slot shading: inner top shadow + bottom catch-light
            drawRect(
              brush =
                Brush.verticalGradient(
                  colors = listOf(t.wellInnerShadow, Color.Transparent),
                  startY = 0f,
                  endY = 10f,
                ),
              size = Size(size.width, 10f),
            )
            drawLine(
              color = t.wellBottomHighlight,
              start = Offset(5f, size.height - 1f),
              end = Offset(size.width - 5f, size.height - 1f),
              strokeWidth = 1.5f,
            )
          }
          .border(1.dp, trackBorder, trackShape)
          .padding(3.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      Box(
        modifier =
          Modifier.offset(x = thumbOffset, y = thumbPressOffset)
            .size(width = 26.dp, height = 24.dp)
            .shadow(thumbShadow, thumbShape, false, t.panelDropShadow, t.panelDropShadow)
            .clip(thumbShape)
            .background(Brush.verticalGradient(listOf(t.keycapTop, t.keycapBottom)))
            .drawBehind {
              // Keycap specular edge + two knurled grip grooves at the trailing corner
              drawLine(
                color = t.panelHighlight.copy(alpha = if (t.isDark) 0.22f else 0.85f),
                start = Offset(4f, 1.5f),
                end = Offset(size.width - 4f, 1.5f),
                strokeWidth = 1.5f,
              )
              val grooveColor = t.keycapBorder.copy(alpha = 0.55f)
              drawLine(
                grooveColor,
                Offset(size.width - 9f, size.height - 8f),
                Offset(size.width - 9f, size.height - 4f),
                1.2f,
              )
              drawLine(
                grooveColor,
                Offset(size.width - 6f, size.height - 8f),
                Offset(size.width - 6f, size.height - 4f),
                1.2f,
              )
            }
            .border(
              width = 1.dp,
              color = if (checked) lerp(t.keycapBorder, activeColor, 0.4f) else t.keycapBorder,
              shape = thumbShape,
            ),
        contentAlignment = Alignment.Center,
      ) {
        LedIndicator(
          color = ledColor,
          glowColor = if (checked) activeColor.copy(alpha = 0.55f) else Color.Transparent,
          size = 10.dp,
        )
      }
    }
  }
}

/**
 * Recessed multi-option segmented track with a raised beveled keycap for the selected item.
 */
@Composable
fun <T> TactileSegmentedControl(
  options: List<Pair<T, String>>,
  selected: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  TactileWell(
    modifier = modifier.fillMaxWidth(),
    cornerRadius = 11.dp,
    contentPadding = PaddingValues(3.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      options.forEach { (value, label) ->
        val isSelected = value == selected
        val capShape = RoundedCornerShape(8.dp)
        Box(
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 44.dp)
              .then(
                if (isSelected) {
                  Modifier.shadow(2.dp, capShape, false, t.panelDropShadow, t.panelDropShadow)
                    .clip(capShape)
                    .background(Brush.verticalGradient(listOf(t.keycapTop, t.keycapBottom)))
                    .border(1.dp, t.keycapBorder, capShape)
                } else {
                  Modifier.clip(capShape)
                }
              )
              .clickable(role = Role.Tab) { onSelect(value) }
              .padding(horizontal = 6.dp, vertical = 8.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (isSelected) {
              LedIndicator(color = t.ledOrange, size = 6.dp)
              Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge,
              color = if (isSelected) t.inkPrimary else t.inkMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

/**
 * Reusable boxed control row with title, description, and trailing widget (switch/button/badge).
 */
@Composable
fun TactileSettingRow(
  title: String,
  description: String,
  modifier: Modifier = Modifier,
  trailing: @Composable () -> Unit,
) {
  val t = VoltChimeTheme.tactile
  Row(
    modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleMedium, color = t.inkPrimary)
      Spacer(modifier = Modifier.height(2.dp))
      Text(text = description, style = MaterialTheme.typography.bodySmall, color = t.inkMuted)
    }
    trailing()
  }
}

/**
 * Physical 3D square checkbox for manual checklist steps (e.g., unverifiable OEM settings).
 * Places minimumInteractiveComponentSize() before .size() and .clickable for a full 48dp target.
 */
@Composable
fun TactileCheckbox(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(7.dp)
  val fill by
    animateColorAsState(
      targetValue = if (checked) t.ledEmerald else t.wellFill,
      label = "checkbox_fill",
    )
  val border by
    animateColorAsState(
      targetValue = if (checked) t.ledEmerald else t.wellBorder,
      label = "checkbox_border",
    )

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(28.dp)
        .shadow(if (checked) 2.dp else 0.dp, shape, false, t.panelDropShadow, t.panelDropShadow)
        .clip(shape)
        .background(fill)
        .border(1.25.dp, border, shape)
        .clickable(role = Role.Checkbox) { onCheckedChange(!checked) },
    contentAlignment = Alignment.Center,
  ) {
    if (checked) {
      Icon(
        imageVector = Icons.Filled.Check,
        contentDescription = contentDescription,
        tint = t.inkOnAccent,
        modifier = Modifier.size(18.dp),
      )
    } else {
      Icon(
        imageVector = Icons.Filled.Check,
        contentDescription = contentDescription,
        tint = Color.Transparent,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

/**
 * Formatting helpers shared by UI screens.
 */
object TactileFormatters {
  fun formatBytes(bytes: Long): String {
    return when {
      bytes < 1024L -> "$bytes B"
      bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
      else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
  }

  fun formatClock(timestampMs: Long): String {
    val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return formatter.format(Date(timestampMs))
  }
}
