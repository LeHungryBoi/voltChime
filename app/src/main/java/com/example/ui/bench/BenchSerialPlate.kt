package com.example.ui.bench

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.domain.GITHUB_REPO_URL
import com.example.ui.components.TactileFormatters
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.viewmodel.VoltChimeUiState
@Composable
internal fun BenchSerialPlate(
  state: VoltChimeUiState,
  sound: BenchSoundPlayer,
  onRequestNotificationPermission: () -> Unit,
  onOpenGithubRepo: () -> Unit,
  onCopyGithubRepoUrl: () -> Unit,
) {
  val shape = RoundedCornerShape(8.dp)
  val ink = Color(0xFF1D1E19)
  val muted = Color(0xFF45463D)
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(
          Brush.linearGradient(
            listOf(Color(0xFFE2E3DB), Color(0xFFBCBDB3), Color(0xFFD5D6CC), Color(0xFFA4A59B))
          )
        )
        .border(1.dp, Color(0xFF4F5049), shape)
        .padding(horizontal = 14.dp, vertical = 12.dp)
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "VOLTCHIME",
            style =
              TextStyle(
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                letterSpacing = 2.2.sp,
              ),
            color = ink,
          )
          Text(
            text = stringResource(R.string.settings_about_title),
            style =
              TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.5.sp,
                letterSpacing = 1.1.sp,
              ),
            color = muted,
          )
        }
        BenchTag(text = "QC PASS", accent = false)
      }
      Spacer(modifier = Modifier.height(8.dp))
      Box(modifier = Modifier.fillMaxWidth().height(1.5.dp).background(Color(0xFF25261F)))
      Spacer(modifier = Modifier.height(6.dp))
      SerialRow(stringResource(R.string.settings_about_version), BuildConfig.VERSION_NAME, ink, muted)
      SerialRow(stringResource(R.string.settings_about_build), "#${BuildConfig.VERSION_CODE}", ink, muted)
      SerialRow(
        stringResource(R.string.settings_about_storage),
        TactileFormatters.formatBytes(state.totalPackStorageBytes),
        ink,
        muted,
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.settings_about_notif_perm),
          style = TextStyle(fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
          color = muted,
          modifier = Modifier.weight(1f),
        )
        if (state.hasNotificationPermission) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            BenchLed(color = Color(0xFF1FA35B), lit = true, size = 8.dp)
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = stringResource(R.string.settings_perm_granted),
              style =
                TextStyle(
                  fontFamily = JetBrainsMonoFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                  letterSpacing = 0.8.sp,
                ),
              color = ink,
            )
          }
        } else {
          BenchKeycapButton(
            text = stringResource(R.string.settings_perm_grant).uppercase(),
            onClick = {
              sound.keyClick()
              onRequestNotificationPermission()
            },
            compact = true,
            modifier = Modifier.width(84.dp).testTag("grant_notif_perm_button"),
          )
        }
      }
      Spacer(modifier = Modifier.height(4.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(6.dp))
              .clickable(role = Role.Button, onClick = onOpenGithubRepo)
              .padding(vertical = 2.dp)
              .testTag("open_github_repo"),
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = stringResource(R.string.settings_about_github_label),
            style = TextStyle(fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
            color = muted,
          )
          Text(
            text = GITHUB_REPO_URL,
            style =
              TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 8.5.sp,
                textDecoration = TextDecoration.Underline,
              ),
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        BenchKeycapButton(
          text = stringResource(R.string.settings_about_github_copy).uppercase(),
          onClick = {
            sound.keyClick()
            onCopyGithubRepoUrl()
          },
          compact = true,
          modifier = Modifier.width(96.dp).testTag("copy_github_repo_url"),
        )
      }
    }
  }
}

@Composable
private fun SerialRow(label: String, value: String, ink: Color, muted: Color) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = TextStyle(fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
      color = muted,
    )
    Text(
      text = value,
      style =
        TextStyle(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.5.sp,
          fontFeatureSettings = "tnum",
        ),
      color = ink,
    )
  }
}
