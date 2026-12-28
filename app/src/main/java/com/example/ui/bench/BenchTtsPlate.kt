package com.example.ui.bench

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.TtsAvailability
import com.example.domain.TtsLanguage
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import java.util.Locale
import kotlin.math.abs
@Composable
internal fun BenchTtsPlate(
  language: TtsLanguage,
  speechRate: Float,
  pitch: Float,
  availability: TtsAvailability,
  sound: BenchSoundPlayer,
  onSelectLanguage: (TtsLanguage) -> Unit,
  onChangeRate: (Float) -> Unit,
  onChangePitch: (Float) -> Unit,
  onResetTone: () -> Unit,
  onOpenSettings: () -> Unit,
  onPreview: () -> Unit,
) {
  val c = BenchTheme.colors
  var lastRateTick by remember { mutableFloatStateOf(speechRate) }
  var lastPitchTick by remember { mutableFloatStateOf(pitch) }
  val langOptions =
    listOf(
      TtsLanguage.EN to stringResource(R.string.voices_tts_lang_en),
      TtsLanguage.JA to stringResource(R.string.voices_tts_lang_ja),
    )
  BenchPlate(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
    BenchSilkHeader(
      title = stringResource(R.string.voices_tts_title),
      trailingContent = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          BenchLed(
            color =
              when (availability) {
                TtsAvailability.AVAILABLE -> c.ledEmerald
                TtsAvailability.MISSING_DATA, TtsAvailability.UNAVAILABLE -> c.ledAmber
                TtsAvailability.CHECKING -> c.ledOff
              },
            lit = availability == TtsAvailability.AVAILABLE,
            size = 7.dp,
          )
          Spacer(modifier = Modifier.width(5.dp))
          BenchFieldLabel(text = "TTS")
        }
      },
    )
    BenchFieldLabel(text = stringResource(R.string.voices_tts_language_label).uppercase(Locale.ROOT))
    Spacer(modifier = Modifier.height(5.dp))
    BenchInterlockRow(
      options = langOptions,
      selected = language,
      onSelect = { lang ->
        sound.latch()
        onSelectLanguage(lang)
      },
      modifier = Modifier.testTag("tts_language_segmented"),
    )
    Spacer(modifier = Modifier.height(8.dp))
    BenchWell(cornerRadius = 7.dp, contentPadding = PaddingValues(10.dp)) {
      Column(modifier = Modifier.fillMaxWidth()) {
        BenchFieldLabel(text = stringResource(R.string.voices_tts_sample_label).uppercase(Locale.ROOT))
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = language.buildPhrase(level = 80, isCharging = false),
          style =
            TextStyle(
              fontFamily = SpaceGroteskFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 14.sp,
              lineHeight = 19.sp,
            ),
          color = c.silkStrong,
        )
      }
    }
    if (availability == TtsAvailability.MISSING_DATA || availability == TtsAvailability.UNAVAILABLE) {
      Spacer(modifier = Modifier.height(8.dp))
      BenchWell(cornerRadius = 7.dp, contentPadding = PaddingValues(10.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.WarningAmber,
              contentDescription = null,
              tint = c.ledAmber,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            BenchLabel(text = stringResource(R.string.voices_tts_missing_title), color = c.ledAmber, sizeSp = 12.5f)
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.voices_tts_missing_desc),
            style = TextStyle(fontFamily = SpaceGroteskFamily, fontSize = 11.5.sp, lineHeight = 16.sp),
            color = c.silkMuted,
          )
          Spacer(modifier = Modifier.height(8.dp))
          BenchKeycapButton(
            text = stringResource(R.string.voices_tts_open_settings),
            onClick = {
              sound.switchClack(true)
              onOpenSettings()
            },
            modifier = Modifier.fillMaxWidth().testTag("tts_missing_open_settings"),
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      PotUnit(
        label = stringResource(R.string.voices_tts_rate_label).uppercase(Locale.ROOT),
        valueText = String.format(Locale.US, "%.2f×", speechRate),
        value = speechRate,
        valueRange = 0.5f..1.8f,
        contentDescription = stringResource(R.string.voices_tts_rate_label),
        testTag = "slider_tts_rate",
        onValueChange = { next ->
          onChangeRate(next)
          if (abs(next - lastRateTick) >= 0.05f) {
            lastRateTick = next
            sound.detent()
          }
        },
      )
      PotUnit(
        label = stringResource(R.string.voices_tts_pitch_label).uppercase(Locale.ROOT),
        valueText = String.format(Locale.US, "%.2f", pitch),
        value = pitch,
        valueRange = 0.6f..1.5f,
        contentDescription = stringResource(R.string.voices_tts_pitch_label),
        testTag = "slider_tts_pitch",
        onValueChange = { next ->
          onChangePitch(next)
          if (abs(next - lastPitchTick) >= 0.05f) {
            lastPitchTick = next
            sound.detent()
          }
        },
      )
    }
    Spacer(modifier = Modifier.height(10.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      BenchKeycapButton(
        text = stringResource(R.string.voices_tts_preview).uppercase(Locale.ROOT),
        onClick = {
          sound.keyClick()
          onPreview()
        },
        variant = BenchKeycapVariant.ACCENT,
        icon = Icons.AutoMirrored.Filled.VolumeUp,
        modifier = Modifier.weight(1.2f).testTag("preview_tts_button"),
      )
      BenchKeycapButton(
        text = stringResource(R.string.voices_tts_reset).uppercase(Locale.ROOT),
        onClick = {
          sound.switchClack(false)
          onResetTone()
        },
        icon = Icons.Filled.RestartAlt,
        compact = true,
        modifier = Modifier.weight(1f).testTag("reset_tts_button"),
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    BenchKeycapButton(
      text = stringResource(R.string.voices_tts_open_settings).uppercase(Locale.ROOT),
      onClick = {
        sound.switchClack(true)
        onOpenSettings()
      },
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
private fun PotUnit(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  contentDescription: String,
  testTag: String,
  onValueChange: (Float) -> Unit,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    BenchPot(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      contentDescription = contentDescription,
      modifier = Modifier.testTag(testTag),
    )
    Spacer(modifier = Modifier.height(4.dp))
    BenchFieldLabel(text = label)
    Spacer(modifier = Modifier.height(4.dp))
    BenchMiniVfd(label = null, value = valueText, valueSizeSp = 12f)
  }
}

@Composable
internal fun BenchAudioFilePlate(
  customLabel: String?,
  sound: BenchSoundPlayer,
  onPickFile: () -> Unit,
  onPreview: () -> Unit,
  onReset: () -> Unit,
) {
  val c = BenchTheme.colors
  val activeName = customLabel ?: stringResource(R.string.voices_file_builtin)
  BenchPlate(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
    BenchSilkHeader(title = stringResource(R.string.voices_file_title), trailing = "SLOT B")
    BenchWell(cornerRadius = 7.dp, contentPadding = PaddingValues(10.dp)) {
      Column(modifier = Modifier.fillMaxWidth()) {
        BenchFieldLabel(text = stringResource(R.string.voices_file_current_label).uppercase(Locale.ROOT))
        Spacer(modifier = Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          BenchLed(color = c.ledEmerald, lit = true, size = 7.dp)
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = activeName,
            style =
              TextStyle(
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 19.sp,
              ),
            color = c.silkStrong,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      BenchKeycapButton(
        text = stringResource(R.string.voices_file_pick).uppercase(Locale.ROOT),
        onClick = {
          sound.keyClick()
          onPickFile()
        },
        compact = true,
        modifier = Modifier.weight(1.3f).testTag("pick_audio_file_button"),
      )
      BenchKeycapButton(
        text = stringResource(R.string.voices_file_preview).uppercase(Locale.ROOT),
        onClick = {
          sound.keyClick()
          onPreview()
        },
        variant = BenchKeycapVariant.ACCENT,
        icon = Icons.Filled.PlayArrow,
        compact = true,
        modifier = Modifier.weight(0.9f).testTag("preview_audio_file_button"),
      )
    }
    if (customLabel != null) {
      Spacer(modifier = Modifier.height(6.dp))
      BenchKeycapButton(
        text = stringResource(R.string.voices_file_reset).uppercase(Locale.ROOT),
        onClick = {
          sound.switchClack(false)
          onReset()
        },
        modifier = Modifier.fillMaxWidth().testTag("reset_audio_file_button"),
      )
    }
  }
}
