package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppTab
import com.example.ui.theme.VoltChimeTheme

private data class TabSpec(
  val tab: AppTab,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
)

private val TAB_SPECS =
  listOf(
    TabSpec(
      AppTab.MONITOR,
      R.string.nav_monitor,
      Icons.Filled.BatteryChargingFull,
      Icons.Outlined.BatteryStd,
      "tab_monitor",
    ),
    TabSpec(
      AppTab.VOICES,
      R.string.nav_voices,
      Icons.Filled.GraphicEq,
      Icons.Outlined.GraphicEq,
      "tab_voices",
    ),
    TabSpec(
      AppTab.SETTINGS,
      R.string.nav_settings,
      Icons.Filled.Tune,
      Icons.Outlined.Tune,
      "tab_settings",
    ),
  )

/**
 * Brushed-plate top hardware header bar with engraved title and a bare LED status lamp
 * (glowing emerald when the service is alive, dark unlit lens when on standby) beside its
 * printed label — not a tappable badge.
 */
@Composable
fun TactileHeaderBar(
  serviceRunning: Boolean,
  isPaused: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  val statusColor =
    when {
      isPaused -> t.ledAmber
      serviceRunning -> t.ledEmerald
      else -> t.ledOff
    }
  val statusGlow =
    when {
      isPaused -> t.ledAmberGlow
      serviceRunning -> t.ledEmeraldGlow
      else -> Color.Transparent
    }
  val statusLabelRes =
    when {
      isPaused -> R.string.monitor_status_paused
      serviceRunning -> R.string.monitor_status_active
      else -> R.string.monitor_status_standby
    }
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(Brush.verticalGradient(listOf(t.panelTop, t.panelBottom)))
        .statusBarsPadding()
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.headlineSmall,
          color = t.inkPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = stringResource(R.string.app_subtitle),
          style = MaterialTheme.typography.labelSmall,
          color = t.inkMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Row(
        modifier = Modifier.padding(vertical = 4.dp).testTag("header_status_badge"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LedIndicator(
          color = statusColor,
          glowColor = statusGlow,
          size = 12.dp,
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
          text = stringResource(statusLabelRes),
          style = MaterialTheme.typography.labelSmall,
          color = if (serviceRunning || isPaused) t.inkPrimary else t.inkMuted,
          maxLines = 1,
        )
      }
    }
    TactileDivider()
  }
}

/**
 * Raised tactile bottom navigation dock for phone/compact widths, respecting navigation bar insets.
 */
@Composable
fun TactileBottomDock(
  selectedTab: AppTab,
  onSelectTab: (AppTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .shadow(10.dp, clip = false, ambientColor = t.panelDropShadow, spotColor = t.panelDropShadow)
        .background(Brush.verticalGradient(listOf(t.panelTop, t.panelBottom)))
        .navigationBarsPadding()
  ) {
    TactileDivider()
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
      TactileWell(
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(4.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TAB_SPECS.forEach { spec ->
            val selected = spec.tab == selectedTab
            DockKeycap(
              spec = spec,
              selected = selected,
              onClick = { onSelectTab(spec.tab) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

/**
 * Side tactile hardware navigation rail for tablet / unfolded expanded screens.
 */
@Composable
fun TactileNavRail(
  selectedTab: AppTab,
  onSelectTab: (AppTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  Row(
    modifier =
      modifier
        .fillMaxHeight()
        .width(104.dp)
        .background(Brush.horizontalGradient(listOf(t.panelTop, t.panelBottom)))
        .statusBarsPadding()
        .navigationBarsPadding()
  ) {
    Column(
      modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 10.dp, vertical = 18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      TAB_SPECS.forEach { spec ->
        DockKeycap(
          spec = spec,
          selected = spec.tab == selectedTab,
          onClick = { onSelectTab(spec.tab) },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
    Box(modifier = Modifier.fillMaxHeight().width(1.dp).background(t.grooveDark))
  }
}

@Composable
private fun DockKeycap(
  spec: TabSpec,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val t = VoltChimeTheme.tactile
  val shape = RoundedCornerShape(9.dp)
  Column(
    modifier =
      modifier
        .testTag(spec.tag)
        .heightIn(min = 52.dp)
        .then(
          if (selected) {
            Modifier.shadow(3.dp, shape, false, t.panelDropShadow, t.panelDropShadow)
              .clip(shape)
              .background(Brush.verticalGradient(listOf(t.keycapTop, t.keycapBottom)))
              .border(1.dp, t.keycapBorder, shape)
          } else {
            Modifier.clip(shape)
          }
        )
        .clickable(role = Role.Tab, onClick = onClick)
        .padding(vertical = 6.dp, horizontal = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
      contentDescription = stringResource(spec.labelRes),
      tint = if (selected) (if (t.isDark) t.ledOrange else t.primaryBottom) else t.inkMuted,
      modifier = Modifier.size(21.dp),
    )
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = stringResource(spec.labelRes),
      style = MaterialTheme.typography.labelSmall,
      color = if (selected) t.inkPrimary else t.inkMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(3.dp))
    Box(
      modifier =
        Modifier.width(if (selected) 16.dp else 6.dp)
          .height(2.5.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(if (selected) t.ledOrange else t.wellBorder.copy(alpha = 0.45f))
    )
  }
}
