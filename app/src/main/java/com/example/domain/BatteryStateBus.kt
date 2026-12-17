package com.example.domain

import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory reactive event bus shared between the background monitoring service,
 * audio coordinator, and presentation ViewModel.
 */
class BatteryStateBus {
  private val nextEventId = AtomicLong(1L)

  private val _snapshot = MutableStateFlow(BatterySnapshot())
  val snapshot: StateFlow<BatterySnapshot> = _snapshot.asStateFlow()

  private val _recentEvents = MutableStateFlow<List<AnnouncementEvent>>(emptyList())
  val recentEvents: StateFlow<List<AnnouncementEvent>> = _recentEvents.asStateFlow()

  fun updateBattery(level: Int?, isCharging: Boolean, isFull: Boolean) {
    _snapshot.update { current ->
      current.copy(level = level ?: current.level, isCharging = isCharging, isFull = isFull)
    }
  }

  fun setServiceRunning(running: Boolean) {
    _snapshot.update { it.copy(serviceRunning = running) }
  }

  fun setLastAnnouncedLevel(level: Int?) {
    _snapshot.update { it.copy(lastAnnouncedLevel = level) }
  }

  fun recordEvent(
    level: Int,
    isCharging: Boolean,
    sourceLabel: String,
    isPreview: Boolean,
    usedTtsFallback: Boolean,
    wasMuted: Boolean,
  ) {
    val event =
      AnnouncementEvent(
        id = nextEventId.getAndIncrement(),
        timestampMs = System.currentTimeMillis(),
        level = level,
        isCharging = isCharging,
        sourceLabel = sourceLabel,
        isPreview = isPreview,
        usedTtsFallback = usedTtsFallback,
        wasMuted = wasMuted,
      )
    _recentEvents.update { existing -> (listOf(event) + existing).take(MAX_LOG_ENTRIES) }
  }

  fun clearEvents() {
    _recentEvents.value = emptyList()
  }

  companion object {
    private const val MAX_LOG_ENTRIES = 25
  }
}
