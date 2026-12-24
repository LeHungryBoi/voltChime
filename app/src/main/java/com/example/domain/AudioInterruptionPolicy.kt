package com.example.domain

enum class AudioActivityCategory {
  MEDIA,
  CALL,
  ALARM,
  ASSISTANT,
  NOTIFICATION,
}

sealed interface AudioInterruptionDecision {
  data object Proceed : AudioInterruptionDecision

  /** Hard blocker active (media / call / alarm / assistant): skip this announcement silently. */
  data object Skip : AudioInterruptionDecision

  /** Only a notification sound is active: wait [delayMs] and re-check. */
  data class Delay(val delayMs: Long) : AudioInterruptionDecision
}

/**
 * Pure policy deciding how an automatic battery announcement reacts to other active audio
 * and to the device lock state. Hard blockers win over notification delays. Manual previews
 * bypass this policy entirely.
 */
object AudioInterruptionPolicy {
  const val NOTIFICATION_DELAY_MS = 1_000L

  fun evaluate(
    active: Set<AudioActivityCategory>,
    settings: AppSettings,
    isDeviceLocked: Boolean,
  ): AudioInterruptionDecision {
    if (settings.announceOnlyWhenLocked && !isDeviceLocked) {
      return AudioInterruptionDecision.Skip
    }
    if (AudioActivityCategory.MEDIA in active && settings.suppressDuringMedia) {
      return AudioInterruptionDecision.Skip
    }
    if (AudioActivityCategory.CALL in active && settings.suppressDuringCalls) {
      return AudioInterruptionDecision.Skip
    }
    if (AudioActivityCategory.ALARM in active && settings.suppressDuringAlarms) {
      return AudioInterruptionDecision.Skip
    }
    if (AudioActivityCategory.ASSISTANT in active && settings.suppressDuringAssistant) {
      return AudioInterruptionDecision.Skip
    }
    if (AudioActivityCategory.NOTIFICATION in active && settings.delayDuringNotification) {
      return AudioInterruptionDecision.Delay(NOTIFICATION_DELAY_MS)
    }
    return AudioInterruptionDecision.Proceed
  }
}
