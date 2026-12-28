package com.example.ui.bench

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Full-bleed VC-800 bench backdrop (dark studio sweep or warm aluminum wash).
 */
@Composable
fun BenchChassisBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val c = BenchTheme.colors
  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(Brush.verticalGradient(listOf(c.backdropTop, c.backdropBottom)))
        .drawBehind {
          // Soft studio key light from upper-left.
          drawRect(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    (if (c.isDark) Color(0xFF60645C) else Color(0xFFFFFAEB))
                      .copy(alpha = if (c.isDark) 0.22f else 0.75f),
                    Color.Transparent,
                  ),
                center = Offset(size.width * 0.5f, size.height * 0.18f),
                radius = size.maxDimension * 0.7f,
              ),
            size = size,
          )
        }
  ) {
    content()
  }
}

/**
 * Raised anodized plate with crisp top highlight, dark border and a bottom thickness lip.
 */
@Composable
fun BenchPlate(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 10.dp,
  contentPadding: PaddingValues = PaddingValues(14.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  val c = BenchTheme.colors
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .shadow(5.dp, shape, clip = false, ambientColor = c.plateBevelLo, spotColor = c.plateBevelLo)
        .clip(shape)
        .background(c.plateBorder)
        .padding(bottom = 3.dp)
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .clip(shape)
          .background(Brush.verticalGradient(listOf(c.plateHi, c.plateMid, c.plateLo)))
          .drawBehind {
            drawLine(
              color = c.plateTopHi,
              start = Offset(cornerRadius.toPx() * 0.5f, 1.5f),
              end = Offset(size.width - cornerRadius.toPx() * 0.5f, 1.5f),
              strokeWidth = 1.5f,
            )
          }
          .border(1.dp, c.plateBorder, shape)
          .padding(contentPadding),
      content = content,
    )
  }
}

/**
 * Recessed dark well (glass bezels, keybank tray, slots).
 */
@Composable
fun BenchWell(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 8.dp,
  contentPadding: PaddingValues = PaddingValues(10.dp),
  content: @Composable BoxScope.() -> Unit,
) {
  val c = BenchTheme.colors
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier =
      modifier
        .clip(shape)
        .background(Brush.verticalGradient(listOf(c.wellBg, c.wellLo)))
        .drawBehind {
          drawRect(
            brush =
              Brush.verticalGradient(
                colors = listOf(c.plateBevelLo.copy(alpha = if (c.isDark) 0.85f else 0.38f), Color.Transparent),
                startY = 0f,
                endY = 14f,
              ),
            size = Size(size.width, 14f),
          )
          drawLine(
            color = c.wellLip,
            start = Offset(4f, size.height - 1f),
            end = Offset(size.width - 4f, size.height - 1f),
            strokeWidth = 1.5f,
          )
        }
        .border(1.dp, c.plateBorder.copy(alpha = 0.85f), shape)
        .padding(contentPadding),
    content = content,
  )
}

/** Embossed groove separator: dark recessed line over a bright catch-light. */
@Composable
fun BenchGroove(modifier: Modifier = Modifier) {
  val c = BenchTheme.colors
  Column(modifier = modifier.fillMaxWidth()) {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(c.grooveDark))
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(c.grooveLight))
  }
}

/** Printed silkscreen plate header: left title, optional right serial/code. */
@Composable
fun BenchSilkHeader(
  title: String,
  modifier: Modifier = Modifier,
  trailing: String? = null,
  trailingContent: (@Composable () -> Unit)? = null,
) {
  val c = BenchTheme.colors
  Row(
    modifier = modifier.fillMaxWidth().padding(bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = title,
      style =
        TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 9.5.sp,
          lineHeight = 12.sp,
          letterSpacing = 1.3.sp,
        ),
      color = c.silkMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f, fill = false),
    )
    if (trailingContent != null) {
      trailingContent()
    } else if (!trailing.isNullOrBlank()) {
      Text(
        text = trailing,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 9.sp,
            lineHeight = 12.sp,
            letterSpacing = 1.1.sp,
          ),
        color = c.silkDim,
        maxLines = 1,
      )
    }
  }
}

/** Decorative Torx/Phillips fastener. */
@Composable
fun BenchScrew(modifier: Modifier = Modifier, size: Dp = 9.dp, rotation: Float = 0f) {
  val c = BenchTheme.colors
  Canvas(modifier = modifier.size(size)) {
    val r = this.size.minDimension / 2f
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(Color(0xFFB9BAB4), Color(0xFF6E6F69), Color(0xFF2B2C28)),
          center = Offset(r * 0.7f, r * 0.65f),
          radius = r * 1.4f,
        ),
      radius = r,
    )
    drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = r, style = Stroke(width = 1.2f))
    rotate(rotation) {
      drawLine(
        color = Color.Black.copy(alpha = 0.7f),
        start = Offset(center.x - r * 0.55f, center.y),
        end = Offset(center.x + r * 0.55f, center.y),
        strokeWidth = r * 0.22f,
      )
      drawLine(
        color = Color.Black.copy(alpha = 0.7f),
        start = Offset(center.x, center.y - r * 0.55f),
        end = Offset(center.x, center.y + r * 0.55f),
        strokeWidth = r * 0.22f,
      )
    }
    drawCircle(color = c.plateTopHi.copy(alpha = 0.35f), radius = r * 0.18f, center = Offset(r * 0.6f, r * 0.55f))
  }
}

/** Through-hole jewel LED with optional bloom when lit. */
@Composable
fun BenchLed(
  color: Color,
  modifier: Modifier = Modifier,
  lit: Boolean = true,
  size: Dp = 8.dp,
) {
  val c = BenchTheme.colors
  Canvas(modifier = modifier.size(size)) {
    val r = this.size.minDimension / 2f
    val center = center
    if (lit) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.6f), Color.Transparent),
            center = center,
            radius = r * 1.9f,
          ),
        radius = r * 1.9f,
        center = center,
      )
    }
    drawCircle(color = if (c.isDark) Color(0xFF171815) else Color(0xFF6F6A5E), radius = r * 0.92f)
    drawCircle(color = if (lit) color else c.ledOff, radius = r * 0.66f)
    if (lit) {
      drawCircle(
        color = Color.White.copy(alpha = 0.78f),
        radius = r * 0.2f,
        center = Offset(center.x - r * 0.2f, center.y - r * 0.22f),
      )
    }
  }
}

/** Small recessed amber VFD readout chip (counters, take readout, pot values). */
@Composable
fun BenchMiniVfd(
  label: String?,
  value: String,
  modifier: Modifier = Modifier,
  valueSizeSp: Float = 13f,
) {
  val c = BenchTheme.colors
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(4.dp))
        .background(
          Brush.verticalGradient(listOf(Color(0xFF2A1D08), Color(0xFF120C04), Color(0xFF0A0703)))
        )
        .border(1.dp, Color(0xFF0C0D0B), RoundedCornerShape(4.dp))
        .padding(horizontal = 8.dp, vertical = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.End) {
      if (!label.isNullOrBlank()) {
        Text(
          text = label,
          style =
            TextStyle(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 7.5.sp,
              lineHeight = 9.sp,
              letterSpacing = 1.sp,
            ),
          color = Color(0x73FFB43C),
          maxLines = 1,
        )
      }
      Text(
        text = value,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = valueSizeSp.sp,
            lineHeight = (valueSizeSp * 1.2f).sp,
            letterSpacing = 0.6.sp,
            fontFeatureSettings = "tnum",
            shadow =
              androidx.compose.ui.graphics.Shadow(
                color = Color(0xCCFF9E14),
                offset = Offset.Zero,
                blurRadius = 8f,
              ),
          ),
        color = Color(0xFFFFBE50),
        maxLines = 1,
      )
    }
  }
}

/** Tiny silkscreen tag badge (BUILT-IN, EN, 8 TAKES, CHG). */
@Composable
fun BenchTag(
  text: String,
  modifier: Modifier = Modifier,
  ledColor: Color? = null,
  accent: Boolean = false,
) {
  val c = BenchTheme.colors
  val shape = RoundedCornerShape(4.dp)
  Row(
    modifier =
      modifier
        .clip(shape)
        .background(if (accent) c.accent.copy(alpha = 0.18f) else c.wellBg)
        .border(1.dp, if (accent) c.accent.copy(alpha = 0.55f) else c.plateBorder, shape)
        .padding(horizontal = 5.dp, vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (ledColor != null) {
      BenchLed(color = ledColor, lit = true, size = 6.dp)
      Box(modifier = Modifier.size(width = 3.dp, height = 1.dp))
    }
    Text(
      text = text,
      style =
        TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 8.sp,
          lineHeight = 10.sp,
          letterSpacing = 0.8.sp,
        ),
      color = if (accent) c.accentHi else c.silk,
      maxLines = 1,
    )
  }
}

/** Small engraved field label used above controls. */
@Composable
fun BenchFieldLabel(text: String, modifier: Modifier = Modifier) {
  val c = BenchTheme.colors
  Text(
    text = text,
    style =
      TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 9.sp,
        lineHeight = 12.sp,
        letterSpacing = 1.2.sp,
      ),
    color = c.silkMuted,
    maxLines = 1,
  )
}

/** Printed body label (Space Grotesk semibold) in the chassis ink color. */
@Composable
fun BenchLabel(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = BenchTheme.colors.silkStrong,
  sizeSp: Float = 13f,
  maxLines: Int = 1,
) {
  Text(
    text = text,
    style =
      TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * 1.35f).sp,
        letterSpacing = 0.1.sp,
      ),
    color = color,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier,
  )
}
