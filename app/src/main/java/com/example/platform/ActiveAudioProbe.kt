package com.example.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import com.example.domain.AudioActivityCategory

/**
 * Reads the device's currently active audio playback sessions and maps them to the
 * interruption categories used by [com.example.domain.AudioInterruptionPolicy].
 *
 * API 26+ exposes active playback configurations with AudioAttributes usages (media, game,
 * alarm, assistant, calls, notifications); older versions fall back to music-active detection
 * plus the AudioManager mode for calls.
 */
class ActiveAudioProbe(context: Context) {

  private val audioManager =
    context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

  fun activeCategories(): Set<AudioActivityCategory> {
    val categories = mutableSetOf<AudioActivityCategory>()

    val mode = runCatching { audioManager.mode }.getOrDefault(AudioManager.MODE_NORMAL)
    val callActive =
      mode == AudioManager.MODE_IN_CALL ||
        mode == AudioManager.MODE_IN_COMMUNICATION ||
        mode == AudioManager.MODE_RINGTONE ||
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
          mode == AudioManager.MODE_CALL_SCREENING)
    if (callActive) categories.add(AudioActivityCategory.CALL)

    if (runCatching { audioManager.isMusicActive }.getOrDefault(false)) {
      categories.add(AudioActivityCategory.MEDIA)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val configurations =
        runCatching { audioManager.activePlaybackConfigurations }.getOrNull().orEmpty()
      configurations.forEach { configuration ->
        val usage = runCatching { configuration.audioAttributes?.usage }.getOrNull()
        if (usage != null) {
          categorizeUsage(usage)?.let { categories.add(it) }
        }
      }
    }
    return categories
  }

  private fun categorizeUsage(usage: Int): AudioActivityCategory? =
    when (usage) {
      AudioAttributes.USAGE_MEDIA,
      AudioAttributes.USAGE_GAME -> AudioActivityCategory.MEDIA
      AudioAttributes.USAGE_ALARM -> AudioActivityCategory.ALARM
      AudioAttributes.USAGE_VOICE_COMMUNICATION,
      AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING,
      AudioAttributes.USAGE_NOTIFICATION_RINGTONE -> AudioActivityCategory.CALL
      AudioAttributes.USAGE_NOTIFICATION,
      AudioAttributes.USAGE_NOTIFICATION_EVENT,
      AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_REQUEST,
      AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT,
      AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_DELAYED ->
        AudioActivityCategory.NOTIFICATION
      else ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            usage == AudioAttributes.USAGE_ASSISTANT
        ) {
          AudioActivityCategory.ASSISTANT
        } else {
          null
        }
    }
}
