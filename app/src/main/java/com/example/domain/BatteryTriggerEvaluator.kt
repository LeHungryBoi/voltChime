package com.example.domain

/**
 * Pure, side-effect-free decision rules for deciding whether a battery percentage update
 * should trigger a 10% step announcement.
 */
object BatteryTriggerEvaluator {

  /**
   * Returns true only when:
   * 1. A previous battery level was already observed (prevents firing on initial sticky read).
   * 2. The current level is in 0..100, differs from the previous level, and is a multiple of 10.
   * 3. This exact level was not already the last announced level (deduplication).
   * 4. The direction of movement matches an enabled toggle (discharging vs. charging).
   */
  fun shouldAnnounce(
    previousLevel: Int?,
    currentLevel: Int,
    announceDischarging: Boolean,
    announceCharging: Boolean,
    lastAnnouncedLevel: Int?,
  ): Boolean {
    if (previousLevel == null) return false
    if (currentLevel !in 0..100) return false
    if (currentLevel == previousLevel) return false
    if (currentLevel % 10 != 0) return false
    if (currentLevel == lastAnnouncedLevel) return false

    val isDropping = currentLevel < previousLevel
    val isRising = currentLevel > previousLevel
    return (isDropping && announceDischarging) || (isRising && announceCharging)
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
