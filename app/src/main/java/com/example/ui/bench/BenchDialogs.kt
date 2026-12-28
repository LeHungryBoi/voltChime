package com.example.ui.bench

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.VoicePackRepository
import com.example.domain.VoicePack
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun BenchFormatGuideDialog(
  sound: BenchSoundPlayer,
  onExportTemplate: () -> Unit,
  onDismiss: () -> Unit,
) {
  val c = BenchTheme.colors
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = true),
  ) {
    BenchPlate(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
      BenchSilkHeader(
        title = stringResource(R.string.guide_title),
        trailingContent = { BenchLed(color = c.ledOrange, lit = true, size = 7.dp) },
      )
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(max = 420.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(9.dp),
      ) {
        GuideBodyText(stringResource(R.string.guide_intro), c.silkMuted)
        GuideSectionLabel(stringResource(R.string.guide_layout_label))
        GuideCodeWell(VoicePackRepository.SAMPLE_LAYOUT_TREE, lcd = true)
        GuideSectionLabel(stringResource(R.string.guide_manifest_label))
        GuideCodeWell(VoicePackRepository.SAMPLE_MANIFEST_JSON, lcd = false)
        GuideSectionLabel(stringResource(R.string.guide_multitake_label))
        GuideCodeWell(VoicePackRepository.SAMPLE_MULTITAKE_TREE, lcd = true)
        GuideCodeWell(VoicePackRepository.SAMPLE_MULTITAKE_MANIFEST_JSON, lcd = false)
        GuideBodyText(stringResource(R.string.guide_rules), c.silkMuted)
      }
      BenchGroove(modifier = Modifier.padding(vertical = 10.dp))
      BenchKeycapButton(
        text = stringResource(R.string.guide_export_template).uppercase(),
        onClick = {
          sound.keyClick()
          onExportTemplate()
        },
        variant = BenchKeycapVariant.ACCENT,
        icon = Icons.Filled.Download,
        modifier = Modifier.fillMaxWidth().testTag("export_template_button"),
      )
      Spacer(modifier = Modifier.height(5.dp))
      BenchKeycapButton(
        text = stringResource(R.string.guide_close).uppercase(),
        onClick = {
          sound.keyClick()
          onDismiss()
        },
        modifier = Modifier.fillMaxWidth().testTag("close_guide_button"),
      )
    }
  }
}

@Composable
private fun GuideBodyText(text: String, color: Color) {
  Text(
    text = text,
    style = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 12.sp, lineHeight = 17.sp),
    color = color,
  )
}

@Composable
private fun GuideSectionLabel(text: String) {
  BenchFieldLabel(text = text)
}

@Composable
private fun GuideCodeWell(text: String, lcd: Boolean) {
  val c = BenchTheme.colors
  if (lcd) {
    BenchWell(cornerRadius = 6.dp, contentPadding = PaddingValues(9.dp)) {
      Text(
        text = text,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
            color = Color(0xFFFFC258),
          ),
      )
    }
  } else {
    BenchWell(cornerRadius = 6.dp, contentPadding = PaddingValues(9.dp)) {
      Text(
        text = text,
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
            color = c.silk,
          ),
      )
    }
  }
}

@Composable
fun BenchDeletePackDialog(
  pack: VoicePack,
  sound: BenchSoundPlayer,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val c = BenchTheme.colors
  Dialog(onDismissRequest = onDismiss) {
    BenchPlate(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
      Text(
        text = stringResource(R.string.voices_pack_delete_title),
        style =
          TextStyle(
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 23.sp,
          ),
        color = c.silkStrong,
      )
      Spacer(modifier = Modifier.height(8.dp))
      BenchWell(cornerRadius = 7.dp, contentPadding = PaddingValues(10.dp)) {
        Text(
          text = stringResource(R.string.voices_pack_delete_message, pack.name),
          style = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 13.sp, lineHeight = 18.sp),
          color = c.silk,
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BenchKeycapButton(
          text = stringResource(R.string.voices_pack_delete_cancel).uppercase(),
          onClick = {
            sound.switchClack(false)
            onDismiss()
          },
          modifier = Modifier.weight(1f).testTag("cancel_delete_pack_button"),
        )
        BenchKeycapButton(
          text = stringResource(R.string.voices_pack_delete_confirm).uppercase(),
          onClick = {
            // Removing a rack module in the V2 sound set uses the cam-latch clunk.
            sound.camClunk(false)
            onConfirm()
          },
          variant = BenchKeycapVariant.DANGER,
          modifier = Modifier.weight(1f).testTag("confirm_delete_pack_button"),
        )
      }
    }
  }
}
