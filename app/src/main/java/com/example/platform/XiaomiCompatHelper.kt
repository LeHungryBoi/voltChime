package com.example.platform

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.example.domain.BatteryOptimizationStatus
import java.util.Locale

enum class SettingsLaunchResult {
  OPENED_DIRECT,
  OPENED_FALLBACK,
  FAILED,
}

enum class SystemSettingsTarget {
  XIAOMI_AUTOSTART,
  XIAOMI_BATTERY_SAVER,
  APP_NOTIFICATIONS,
  TTS_ENGINE,
  APP_DETAILS,
}

/**
 * Detects Xiaomi / Redmi / POCO (MIUI & HyperOS) hardware and launches reliable
 * vendor or standard Android settings pages with safe fallbacks.
 */
object XiaomiCompatHelper {

  fun isXiaomiDevice(): Boolean {
    if (isLineageOs()) return false
    val brand = Build.BRAND.orEmpty().lowercase(Locale.ROOT)
    val manufacturer = Build.MANUFACTURER.orEmpty().lowercase(Locale.ROOT)
    if (brand in XIAOMI_BRANDS || manufacturer in XIAOMI_BRANDS) return true
    // Fallback for MIUI/HyperOS ports and ROMs that report a non-Xiaomi brand.
    return MIUI_HYPEROS_PROPS.any { readSystemProperty(it) != null }
  }

  /**
   * Detects LineageOS/CyanogenMod traces (including Xiaomi hardware running LineageOS) so
   * the MIUI/HyperOS setup UI is never shown on AOSP-based custom ROMs.
   */
  fun isLineageOs(): Boolean {
    if (LINEAGE_PROPS.any { readSystemProperty(it) != null }) return true
    val fingerprint = Build.FINGERPRINT.orEmpty().lowercase(Locale.ROOT)
    val display = Build.DISPLAY.orEmpty().lowercase(Locale.ROOT)
    return LINEAGE_TRACES.any { trace ->
      fingerprint.contains(trace) || display.contains(trace)
    }
  }

  /**
   * Reads a hidden Android system property through reflection. Returns null when the property
   * is empty or inaccessible (hidden-API restrictions on newer Android releases).
   */
  private fun readSystemProperty(key: String): String? =
    runCatching {
        val properties = Class.forName("android.os.SystemProperties")
        val getter = properties.getMethod("get", String::class.java)
        (getter.invoke(null, key) as? String)?.trim()?.takeIf { it.isNotEmpty() }
      }
      .getOrNull()

  /**
   * Reads Android's public Doze exemption and background restriction flags (no permission needed).
   * Note: Some HyperOS builds track their own Battery Saver tier separately from PowerManager.
   */
  fun checkBatteryOptimization(context: Context): BatteryOptimizationStatus {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val ignoring =
      runCatching { powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true }
        .getOrDefault(false)
    if (ignoring) return BatteryOptimizationStatus.UNRESTRICTED

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      val restricted =
        runCatching { activityManager?.isBackgroundRestricted == true }.getOrDefault(false)
      if (restricted) return BatteryOptimizationStatus.RESTRICTED
    }
    return BatteryOptimizationStatus.OPTIMIZED
  }

  /**
   * Returns true only when app notifications are enabled AND the monitor channel is not muted/blocked.
   */
  fun areNotificationsActive(context: Context, channelId: String): Boolean {
    if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      val channel = manager?.getNotificationChannel(channelId)
      if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) {
        return false
      }
    }
    return true
  }

  fun openTarget(context: Context, target: SystemSettingsTarget): SettingsLaunchResult {
    return when (target) {
      SystemSettingsTarget.XIAOMI_AUTOSTART ->
        tryIntents(
          context = context,
          intents =
            listOf(
              Intent().setComponent(
                ComponentName(
                  "com.miui.securitycenter",
                  "com.miui.permcenter.autostart.AutoStartManagementActivity",
                )
              ),
              Intent().setComponent(
                ComponentName(
                  "com.miui.securitycenter",
                  "com.miui.permcenter.permissions.PermissionsEditorActivity",
                )
              ),
            ),
          allowAppDetailsFallback = true,
        )
      SystemSettingsTarget.XIAOMI_BATTERY_SAVER ->
        tryIntents(
          context = context,
          intents =
            listOfNotNull(
              Intent().apply {
                component =
                  ComponentName(
                    "com.miui.powerkeeper",
                    "com.miui.powerkeeper.ui.HiddenAppsConfigActivity",
                  )
                putExtra("package_name", context.packageName)
                putExtra("package_label", "VoltChime")
              },
              Intent("miui.intent.action.POWER_HIDE_MODE_APP_LIST").apply {
                addCategory(Intent.CATEGORY_DEFAULT)
              },
              // Standard Android "allow background activity" dialog (AOSP / Pixel / others).
              Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
              },
            ),
          allowAppDetailsFallback = true,
        )
      SystemSettingsTarget.APP_NOTIFICATIONS ->
        tryIntents(
          context = context,
          intents =
            listOf(
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                  putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
              } else {
                buildAppDetailsIntent(context)
              }
            ),
          allowAppDetailsFallback = true,
        )
      SystemSettingsTarget.TTS_ENGINE ->
        tryIntents(
          context = context,
          intents =
            listOf(
              Intent("com.android.settings.TTS_SETTINGS"),
              Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            ),
          allowAppDetailsFallback = false,
        )
      SystemSettingsTarget.APP_DETAILS ->
        if (launchSingle(context, buildAppDetailsIntent(context))) SettingsLaunchResult.OPENED_DIRECT
        else SettingsLaunchResult.FAILED
    }
  }

  private fun tryIntents(
    context: Context,
    intents: List<Intent>,
    allowAppDetailsFallback: Boolean,
  ): SettingsLaunchResult {
    for (intent in intents) {
      if (launchSingle(context, intent)) return SettingsLaunchResult.OPENED_DIRECT
    }
    if (allowAppDetailsFallback && launchSingle(context, buildAppDetailsIntent(context))) {
      return SettingsLaunchResult.OPENED_FALLBACK
    }
    return SettingsLaunchResult.FAILED
  }

  private fun launchSingle(context: Context, intent: Intent): Boolean {
    return runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  private fun buildAppDetailsIntent(context: Context): Intent =
    Intent(
      Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
      Uri.fromParts("package", context.packageName, null),
    )

  private val XIAOMI_BRANDS = setOf("xiaomi", "redmi", "poco", "blackshark")

  private val LINEAGE_PROPS =
    listOf(
      "ro.lineage.version",
      "ro.lineage.build.version",
      "ro.modversion",
      "ro.cm.version",
    )

  private val LINEAGE_TRACES = listOf("lineage", "cyanogen")

  private val MIUI_HYPEROS_PROPS =
    listOf(
      "ro.miui.ui.version.name",
      "ro.miui.ui.version.code",
      "ro.mi.os.version.name",
      "ro.mi.os.version.incremental",
    )
}
