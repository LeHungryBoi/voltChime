package com.example.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.VoltChimeApp
import com.example.domain.AppSettings
import com.example.domain.AudioInterruptionDecision
import com.example.domain.AudioInterruptionPolicy
import com.example.domain.BatteryTriggerEvaluator
import com.example.domain.OutputMode
import com.example.domain.TtsLanguage
import com.example.platform.ActiveAudioProbe
import com.example.platform.BatteryReader
import com.example.platform.LocaleController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Lightweight START_STICKY foreground service (specialUse) that passively listens to
 * dynamically registered ACTION_BATTERY_CHANGED broadcasts without polling timers.
 */
class BatteryMonitorService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  @Volatile private var currentSettings = AppSettings()
  private var previousLevel: Int? = null
  private var lastAnnouncedLevel: Int? = null
  private var lastAnnouncedAtMs: Long = 0L
  private var receiverRegistered = false
  private var foregroundStarted = false
  private var pendingAnnouncementJob: Job? = null

  private val activeAudioProbe by lazy { ActiveAudioProbe(applicationContext) }

  private val keyguardManager by lazy {
    applicationContext.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
  }

  private fun isDeviceLocked(): Boolean =
    runCatching { keyguardManager.isKeyguardLocked }.getOrDefault(false)

  private val container
    get() = (application as VoltChimeApp).container

  private val batteryReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        if (intent == null) return
        val reading = BatteryReader.parseIntent(intent)
        container.batteryStateBus.updateBattery(reading.level, reading.isCharging, reading.isFull)

        val level = reading.level ?: return
        val settings = currentSettings
        val nowMs = SystemClock.elapsedRealtime()
        val decision =
          BatteryTriggerEvaluator.evaluate(
            previousLevel = previousLevel,
            currentLevel = level,
            announceDischarging = settings.announceDischarging,
            announceCharging = settings.announceCharging,
            lastAnnouncedLevel = lastAnnouncedLevel,
            lastAnnouncedAtMs = lastAnnouncedAtMs,
            nowMs = nowMs,
            stepPercent = settings.announcementInterval.percent,
          )

        val levelChanged = previousLevel != level
        previousLevel = level

        if (decision != null) {
          lastAnnouncedLevel = decision.step
          lastAnnouncedAtMs = nowMs
          container.batteryStateBus.setLastAnnouncedLevel(decision.step)
          pendingAnnouncementJob?.cancel()
          pendingAnnouncementJob = null
          if (!settings.paused) {
            scheduleAnnouncementWithAudioPolicy(decision.step, reading.isCharging, settings)
          }
        }

        if (levelChanged) {
          updateNotification(level, settings)
        }
      }
    }

  override fun onCreate() {
    super.onCreate()
    ensureNotificationChannel(this)
    container.batteryStateBus.setServiceRunning(true)

    val initial = BatteryReader.readCurrent(this)
    previousLevel = initial.level
    container.batteryStateBus.updateBattery(initial.level, initial.isCharging, initial.isFull)

    serviceScope.launch {
      container.voicePackRepository.refresh()
    }

    serviceScope.launch {
      container.settingsRepository.settings.collectLatest { settings ->
        currentSettings = settings
        if (settings.paused) {
          pendingAnnouncementJob?.cancel()
          pendingAnnouncementJob = null
          container.announcementCoordinator.stopCurrentPlayback()
        }
        container.announcementCoordinator.warmUpAndCheck(settings.ttsLanguage)
        val level = previousLevel ?: container.batteryStateBus.snapshot.value.level ?: 0
        updateNotification(level, settings)
      }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      serviceScope.launch {
        container.settingsRepository.setMonitoringEnabled(false)
        stopSelf()
      }
      return START_NOT_STICKY
    }

    val level = previousLevel ?: container.batteryStateBus.snapshot.value.level ?: 0
    val notification = buildNotification(level, currentSettings)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
    foregroundStarted = true

    registerBatteryReceiverIfNeeded()
    return START_STICKY
  }

  override fun onDestroy() {
    if (receiverRegistered) {
      runCatching { unregisterReceiver(batteryReceiver) }
      receiverRegistered = false
    }
    container.batteryStateBus.setServiceRunning(false)
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  /**
   * Automatic announcements check the lock state and other active audio first: media/calls/
   * alarms/assistant skip the alert silently, while a notification sound delays it by one
   * second and re-checks.
   */
  private fun scheduleAnnouncementWithAudioPolicy(
    level: Int,
    isCharging: Boolean,
    settings: AppSettings,
  ) {
    when (
      val decision =
        AudioInterruptionPolicy.evaluate(
          activeAudioProbe.activeCategories(),
          settings,
          isDeviceLocked(),
        )
    ) {
      AudioInterruptionDecision.Skip -> Unit
      AudioInterruptionDecision.Proceed -> announceNow(level, isCharging, settings)
      is AudioInterruptionDecision.Delay -> {
        pendingAnnouncementJob =
          serviceScope.launch {
            var attempts = 0
            var delayMs = decision.delayMs
            while (isActive && attempts < MAX_NOTIFICATION_DELAY_ATTEMPTS) {
              delay(delayMs)
              attempts++
              val latest = currentSettings
              if (latest.paused) return@launch
              when (
                val next =
                  AudioInterruptionPolicy.evaluate(
                    activeAudioProbe.activeCategories(),
                    latest,
                    isDeviceLocked(),
                  )
              ) {
                AudioInterruptionDecision.Skip -> return@launch
                AudioInterruptionDecision.Proceed -> {
                  announceNow(level, isCharging, latest)
                  return@launch
                }
                is AudioInterruptionDecision.Delay -> delayMs = next.delayMs
              }
            }
          }
      }
    }
  }

  private fun announceNow(level: Int, isCharging: Boolean, settings: AppSettings) {
    container.announcementCoordinator.announce(
      level = level,
      isCharging = isCharging,
      settings = settings,
      isPreview = false,
    )
  }

  private fun registerBatteryReceiverIfNeeded() {
    if (receiverRegistered) return
    val filter =
      IntentFilter().apply {
        addAction(Intent.ACTION_BATTERY_CHANGED)
      }
    ContextCompat.registerReceiver(this, batteryReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    receiverRegistered = true
  }

  private fun updateNotification(level: Int, settings: AppSettings) {
    if (!foregroundStarted) return
    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.notify(NOTIFICATION_ID, buildNotification(level, settings))
  }

  private fun buildNotification(level: Int, settings: AppSettings): Notification {
    val localized = LocaleController.wrapContext(this, settings.appLanguage)
    val openIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val stopIntent =
      PendingIntent.getService(
        this,
        1,
        Intent(this, BatteryMonitorService::class.java).setAction(ACTION_STOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val modeLabel =
      when (settings.outputMode) {
        OutputMode.TTS ->
          if (settings.ttsLanguage == TtsLanguage.JA) localized.getString(R.string.mode_tts_short_ja)
          else localized.getString(R.string.mode_tts_short_en)
        OutputMode.AUDIO_FILE -> localized.getString(R.string.mode_audio_file_short)
        OutputMode.VOICE_PACK -> {
          val packs =
            settings.enabledVoicePackIds.mapNotNull {
              container.voicePackRepository.findByIdSync(it)
            }
          when (packs.size) {
            0 -> localized.getString(R.string.mode_pack_none_short)
            1 -> localized.getString(R.string.mode_pack_short, packs.first().name)
            else -> localized.getString(R.string.mode_pack_multi_short, packs.size)
          }
        }
      }

    val body =
      if (settings.paused) {
        localized.getString(R.string.notif_text_paused)
      } else {
        when {
          settings.announceDischarging && settings.announceCharging ->
            localized.getString(
              R.string.notif_text_both,
              settings.announcementInterval.percent,
              modeLabel,
            )
          settings.announceDischarging ->
            localized.getString(
              R.string.notif_text_discharge_only,
              settings.announcementInterval.percent,
              modeLabel,
            )
          settings.announceCharging ->
            localized.getString(
              R.string.notif_text_charge_only,
              settings.announcementInterval.percent,
              modeLabel,
            )
          else -> localized.getString(R.string.notif_text_none, modeLabel)
        }
      }

    val title =
      if (settings.paused) localized.getString(R.string.notif_title_paused, level)
      else localized.getString(R.string.notif_title, level)

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_voltchime)
      .setContentTitle(title)
      .setContentText(body)
      .setOngoing(true)
      .setSilent(true)
      .setOnlyAlertOnce(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setCategory(NotificationCompat.CATEGORY_SERVICE)
      .setContentIntent(openIntent)
      .addAction(0, localized.getString(R.string.notif_action_stop), stopIntent)
      .build()
  }

  companion object {
    const val CHANNEL_ID = "voltchime_monitor_channel"
    const val NOTIFICATION_ID = 1001
    private const val ACTION_STOP = "com.example.service.ACTION_STOP_MONITOR"
    private const val MAX_NOTIFICATION_DELAY_ATTEMPTS = 5

    fun ensureNotificationChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel =
          NotificationChannel(
              CHANNEL_ID,
              context.getString(R.string.notif_channel_name),
              NotificationManager.IMPORTANCE_LOW,
            )
            .apply {
              description = context.getString(R.string.notif_channel_desc)
              setShowBadge(false)
              setSound(null, null)
              enableVibration(false)
            }
        manager.createNotificationChannel(channel)
      }
    }

    fun start(context: Context): Boolean {
      return runCatching {
          val intent = Intent(context.applicationContext, BatteryMonitorService::class.java)
          ContextCompat.startForegroundService(context.applicationContext, intent)
          true
        }
        .getOrDefault(false)
    }

    fun stop(context: Context) {
      runCatching {
        context.applicationContext.stopService(
          Intent(context.applicationContext, BatteryMonitorService::class.java)
        )
      }
    }
  }
}
