package com.example.platform

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
    val brand = Build.BRAND.orEmpty().lowercase(Locale.ROOT)
    val manufacturer = Build.MANUFACTURER.orEmpty().lowercase(Locale.ROOT)
    return brand in XIAOMI_BRANDS || manufacturer in XIAOMI_BRANDS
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
            listOf(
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
}
