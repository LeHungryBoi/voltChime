package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioInterruptionPolicyTest {

  private val baseSettings = AppSettings()

  @Test
  fun proceedWhenNoAudioAndLockGateOff() {
    assertEquals(
      AudioInterruptionDecision.Proceed,
      AudioInterruptionPolicy.evaluate(emptySet(), baseSettings, isDeviceLocked = false),
    )
  }

  @Test
  fun lockGateSkipsWhenUnlocked() {
    val settings = baseSettings.copy(announceOnlyWhenLocked = true)
    assertEquals(
      AudioInterruptionDecision.Skip,
      AudioInterruptionPolicy.evaluate(emptySet(), settings, isDeviceLocked = false),
    )
  }

  @Test
  fun lockGateAllowsWhenLocked() {
    val settings = baseSettings.copy(announceOnlyWhenLocked = true)
    assertEquals(
      AudioInterruptionDecision.Proceed,
      AudioInterruptionPolicy.evaluate(emptySet(), settings, isDeviceLocked = true),
    )
  }

  @Test
  fun lockGateSkipsEvenDuringNotificationDelay() {
    val settings = baseSettings.copy(announceOnlyWhenLocked = true)
    assertEquals(
      AudioInterruptionDecision.Skip,
      AudioInterruptionPolicy.evaluate(
        setOf(AudioActivityCategory.NOTIFICATION),
        settings,
        isDeviceLocked = false,
      ),
    )
  }

  @Test
  fun mediaSuppressionRespectsSwitch() {
    val active = setOf(AudioActivityCategory.MEDIA)
    assertEquals(
      AudioInterruptionDecision.Skip,
      AudioInterruptionPolicy.evaluate(active, baseSettings, isDeviceLocked = true),
    )
    assertEquals(
      AudioInterruptionDecision.Proceed,
      AudioInterruptionPolicy.evaluate(
        active,
        baseSettings.copy(suppressDuringMedia = false),
        isDeviceLocked = true,
      ),
    )
  }

  @Test
  fun notificationDelaysAndHardBlockerWins() {
    assertEquals(
      AudioInterruptionDecision.Delay(AudioInterruptionPolicy.NOTIFICATION_DELAY_MS),
      AudioInterruptionPolicy.evaluate(
        setOf(AudioActivityCategory.NOTIFICATION),
        baseSettings,
        isDeviceLocked = true,
      ),
    )
    assertEquals(
      AudioInterruptionDecision.Skip,
      AudioInterruptionPolicy.evaluate(
        setOf(AudioActivityCategory.NOTIFICATION, AudioActivityCategory.ALARM),
        baseSettings,
        isDeviceLocked = true,
      ),
    )
  }
}
