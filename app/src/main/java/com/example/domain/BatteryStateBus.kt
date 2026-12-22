package com.example.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory reactive event bus shared between the background monitoring service,
 * audio coordinator, and presentation ViewModel.
 */
class BatteryStateBus {
  private val _snapshot = MutableStateFlow(BatterySnapshot())
  val snapshot: StateFlow<BatterySnapshot> = _snapshot.asStateFlow()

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
}
