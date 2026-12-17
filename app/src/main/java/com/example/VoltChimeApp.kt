package com.example

import android.app.Application
import com.example.platform.BatteryReader
import com.example.service.BatteryMonitorService

class VoltChimeApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(applicationContext)
    BatteryMonitorService.ensureNotificationChannel(this)
    val initial = BatteryReader.readCurrent(this)
    container.batteryStateBus.updateBattery(initial.level, initial.isCharging, initial.isFull)
  }
}
