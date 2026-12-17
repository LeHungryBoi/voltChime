package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.VoltChimeApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restarts BatteryMonitorService after device reboot or app update when both
 * monitoringEnabled and autoStartOnBoot are turned on.
 */
class BootCompletedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
      return
    }
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val app = context.applicationContext as? VoltChimeApp ?: return@launch
        val settings = app.container.settingsRepository.settings.first()
        if (settings.monitoringEnabled && settings.autoStartOnBoot) {
          BatteryMonitorService.start(app)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
