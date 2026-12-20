package com.example

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.ThemeMode
import com.example.platform.BatteryReader
import com.example.platform.LocaleController
import com.example.ui.VoltChimeRoot
import com.example.ui.theme.VoltChimeTheme
import com.example.viewmodel.VoltChimeUiEvent
import com.example.viewmodel.VoltChimeViewModel

class MainActivity : ComponentActivity() {

  override fun attachBaseContext(newBase: Context) {
    super.attachBaseContext(LocaleController.wrapContextForSavedLocale(newBase))
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      val viewModel: VoltChimeViewModel = viewModel()
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val isDarkTheme =
        when (state.settings.themeMode) {
          ThemeMode.SYSTEM -> systemDark
          ThemeMode.LIGHT -> false
          ThemeMode.DARK -> true
        }

      LaunchedEffect(isDarkTheme) {
        val barStyle =
          if (isDarkTheme) SystemBarStyle.dark(Color.TRANSPARENT)
          else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
      }

      VoltChimeTheme(darkTheme = isDarkTheme) {
        val snackbarHostState = remember { SnackbarHostState() }
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current

        val notificationPermissionLauncher =
          rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.onNotificationPermissionResult(granted)
          }

        val audioPickerLauncher =
          rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.onCustomAudioPicked(uri)
          }

        val zipPickerLauncher =
          rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.onVoicePackZipPicked(uri)
          }

        val templateExportLauncher =
          rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/zip")
          ) { uri ->
            if (uri != null) viewModel.onExportTemplateUri(uri)
          }

        DisposableEffect(lifecycleOwner) {
          val liveReceiver =
            object : BroadcastReceiver() {
              override fun onReceive(ctx: Context?, intent: Intent?) {
                val reading = BatteryReader.parseIntent(intent)
                (application as VoltChimeApp)
                  .container
                  .batteryStateBus
                  .updateBattery(reading.level, reading.isCharging, reading.isFull)
              }
            }
          var registered = false
          val observer = LifecycleEventObserver { _, event ->
            when (event) {
              Lifecycle.Event.ON_START -> {
                if (!registered) {
                  ContextCompat.registerReceiver(
                    context,
                    liveReceiver,
                    IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                    ContextCompat.RECEIVER_NOT_EXPORTED,
                  )
                  registered = true
                }
              }
              Lifecycle.Event.ON_RESUME -> {
                viewModel.refreshDeviceStatus(fromResume = true)
                viewModel.syncAppLanguageWithPlatform()
              }
              Lifecycle.Event.ON_STOP -> {
                if (registered) {
                  runCatching { context.unregisterReceiver(liveReceiver) }
                  registered = false
                }
              }
              else -> Unit
            }
          }
          lifecycleOwner.lifecycle.addObserver(observer)
          onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (registered) runCatching { context.unregisterReceiver(liveReceiver) }
          }
        }

        LaunchedEffect(viewModel) {
          viewModel.events.collect { event ->
            when (event) {
              is VoltChimeUiEvent.ShowMessage -> {
                val args = event.args.toTypedArray()
                val text =
                  if (args.isEmpty()) context.getString(event.resId)
                  else context.getString(event.resId, *args)
                snackbarHostState.showSnackbar(message = text, duration = SnackbarDuration.Short)
              }
              VoltChimeUiEvent.RequestNotificationPermission -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
              }
              VoltChimeUiEvent.RecreateForLocale -> recreate()
            }
          }
        }

        VoltChimeRoot(
          state = state,
          viewModel = viewModel,
          snackbarHostState = snackbarHostState,
          onLaunchAudioPicker = { audioPickerLauncher.launch(arrayOf("audio/*")) },
          onLaunchZipPicker = {
            zipPickerLauncher.launch(
              arrayOf(
                "application/zip",
                "application/x-zip-compressed",
                "application/octet-stream",
              )
            )
          },
          onLaunchTemplateExport = {
            templateExportLauncher.launch("voltchime-voice-pack-template.zip")
          },
        )
      }
    }
  }
}
