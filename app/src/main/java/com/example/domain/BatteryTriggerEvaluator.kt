package com.example.domain

/**
 * Result of evaluating a battery level change. [step] is the interval boundary that was crossed
 * (the value used for TTS / voice pack selection) and [isRising] is the direction of travel.
 */
data class TriggerDecision(val step: Int, val isRising: Boolean)

/**
 * Pure, side-effect-free decision rules for deciding whether a battery percentage update
 * should trigger a step announcement.
 */
object BatteryTriggerEvaluator {

  /** Minimum time between two announcements for the same boundary (anti-spam). */
  const val SAME_STEP_COOLDOWN_MS: Long = 120_000L

  /**
   * Returns the interval boundary to announce, or null when nothing should fire.
   *
   * Rules:
   * 1. A previous battery level was already observed (prevents firing on initial sticky read).
   * 2. The level actually moved; its direction must match an enabled toggle.
   * 3. At least one boundary (multiples of [stepPercent] in [stepPercent]..100) lies between the
   *    previous and current level. The boundary closest to the current level is chosen, so a jump
   *    straight from 82 to 78 still announces 80 instead of being silently missed. [stepPercent]
   *    defaults to 10; 20 announces only 20, 40, 60, 80 and 100 using the existing clips.
   * 4. The same boundary is not re-announced within [cooldownMs] (stops oscillation spam
   *    when the reported level flickers 80 ↔ 79).
   */
  fun evaluate(
    previousLevel: Int?,
    currentLevel: Int,
    announceDischarging: Boolean,
    announceCharging: Boolean,
    lastAnnouncedLevel: Int?,
    lastAnnouncedAtMs: Long,
    nowMs: Long,
    cooldownMs: Long = SAME_STEP_COOLDOWN_MS,
    stepPercent: Int = 10,
  ): TriggerDecision? {
    if (previousLevel == null) return null
    if (previousLevel !in 0..100 || currentLevel !in 0..100) return null
    if (currentLevel == previousLevel) return null
    if (stepPercent !in 1..100) return null

    val isRising = currentLevel > previousLevel
    if (isRising && !announceCharging) return null
    if (!isRising && !announceDischarging) return null

    val step = crossedStep(previousLevel, currentLevel, stepPercent) ?: return null
    val sameRecentStep =
      step == lastAnnouncedLevel && nowMs - lastAnnouncedAtMs < cooldownMs
    if (sameRecentStep) return null

    return TriggerDecision(step = step, isRising = isRising)
  }

  /**
   * Returns the boundary (a multiple of [stepPercent] in [stepPercent]..100) closest to
   * [currentLevel] that lies between [previousLevel] and [currentLevel], or null if none.
   */
  private fun crossedStep(previousLevel: Int, currentLevel: Int, stepPercent: Int): Int? {
    return if (currentLevel > previousLevel) {
      // Rising: boundary lies in (previousLevel, currentLevel]; most recent = highest.
      val boundary = (currentLevel / stepPercent) * stepPercent
      if (boundary in stepPercent..100 && boundary > previousLevel) boundary else null
    } else {
      // Dropping: boundary lies in [currentLevel, previousLevel); most recent = lowest.
      val boundary = ((currentLevel + stepPercent - 1) / stepPercent) * stepPercent
      if (boundary in stepPercent..100 && boundary < previousLevel) boundary else null
    }
  }

  /**
   * Computes a normalized 0..100 battery percentage from Android's raw level/scale extras.
   */
  fun computePercent(rawLevel: Int, rawScale: Int): Int? {
    if (rawLevel < 0 || rawScale <= 0) return null
    return ((rawLevel * 100f) / rawScale.toFloat()).toInt().coerceIn(0, 100)
  }

  /**
   * Picks the nearest standard 10% step for the quick-test button on the Monitor screen.
   */
  fun nearestPreviewStep(currentLevel: Int?): Int {
    if (currentLevel == null) return 80
    val rounded = ((currentLevel + 5) / 10) * 10
    return rounded.coerceIn(10, 100)
  }
}
