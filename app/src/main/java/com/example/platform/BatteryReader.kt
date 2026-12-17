package com.example.platform

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.example.domain.BatteryTriggerEvaluator

data class RawBatteryReading(
  val level: Int?,
  val isCharging: Boolean,
  val isFull: Boolean,
)

/**
 * Extracts normalized battery level and charge state from Android's sticky ACTION_BATTERY_CHANGED.
 */
object BatteryReader {

  fun readCurrent(context: Context): RawBatteryReading {
    val intent =
      runCatching {
          context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }
        .getOrNull()
    return parseIntent(intent)
  }

  fun parseIntent(intent: Intent?): RawBatteryReading {
    if (intent == null) return RawBatteryReading(level = null, isCharging = false, isFull = false)
    val rawLevel = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val rawScale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    val isFull = status == BatteryManager.BATTERY_STATUS_FULL
    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || (isFull && plugged != 0)
    return RawBatteryReading(
      level = BatteryTriggerEvaluator.computePercent(rawLevel, rawScale),
      isCharging = isCharging,
      isFull = isFull,
    )
  }
}
