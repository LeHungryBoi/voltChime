package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.AppSettings
import com.example.domain.AudioChannel
import com.example.domain.DEFAULT_BUILTIN_PACK_ID
import com.example.domain.OutputMode
import com.example.domain.ThemeMode
import com.example.domain.TtsLanguage
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.voltChimeDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "voltchime_settings")

/**
 * Persists user configuration in Jetpack DataStore Preferences and mirrors only the
 * UI locale tag into a tiny SharedPreferences file for synchronous API 24-32 boot wrapping.
 */
class SettingsRepository(private val appContext: Context) {

  private object Keys {
    val MONITORING_ENABLED = booleanPreferencesKey("monitoring_enabled")
    val ANNOUNCE_DISCHARGING = booleanPreferencesKey("announce_discharging")
    val ANNOUNCE_CHARGING = booleanPreferencesKey("announce_charging")
    val OUTPUT_MODE = stringPreferencesKey("output_mode")
    val TTS_LANGUAGE = stringPreferencesKey("tts_language")
    val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
    val TTS_PITCH = floatPreferencesKey("tts_pitch")
    val CUSTOM_AUDIO_LABEL = stringPreferencesKey("custom_audio_label")
    val ACTIVE_VOICE_PACK_ID = stringPreferencesKey("active_voice_pack_id")
    val APP_LANGUAGE = stringPreferencesKey("app_language")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val MUTE_IN_SILENT_OR_DND = booleanPreferencesKey("mute_in_silent_or_dnd")
    val AUDIO_CHANNEL = stringPreferencesKey("audio_channel")
    val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
    val XIAOMI_BANNER_DISMISSED = booleanPreferencesKey("xiaomi_banner_dismissed")
    val XIAOMI_AUTOSTART_CONFIRMED = booleanPreferencesKey("xiaomi_autostart_confirmed")
    val XIAOMI_RECENTS_CONFIRMED = booleanPreferencesKey("xiaomi_recents_confirmed")
  }

  val settings: Flow<AppSettings> =
    appContext.voltChimeDataStore.data
      .catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
      }
      .map { prefs ->
        AppSettings(
          monitoringEnabled = prefs[Keys.MONITORING_ENABLED] ?: false,
          announceDischarging = prefs[Keys.ANNOUNCE_DISCHARGING] ?: true,
          announceCharging = prefs[Keys.ANNOUNCE_CHARGING] ?: true,
          outputMode = prefs[Keys.OUTPUT_MODE]?.let(OutputMode::fromKey) ?: OutputMode.VOICE_PACK,
          ttsLanguage = TtsLanguage.fromKey(prefs[Keys.TTS_LANGUAGE]),
          ttsSpeechRate = (prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f).coerceIn(0.5f, 1.8f),
          ttsPitch = (prefs[Keys.TTS_PITCH] ?: 1.0f).coerceIn(0.6f, 1.5f),
          customAudioLabel = prefs[Keys.CUSTOM_AUDIO_LABEL],
          activeVoicePackId =
            migrateVoicePackId(prefs[Keys.ACTIVE_VOICE_PACK_ID] ?: DEFAULT_BUILTIN_PACK_ID),
          appLanguage = AppLanguage.fromTag(prefs[Keys.APP_LANGUAGE] ?: readCachedLocaleTag(appContext)),
          themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
          muteInSilentOrDnd = prefs[Keys.MUTE_IN_SILENT_OR_DND] ?: false,
          audioChannel = AudioChannel.fromKey(prefs[Keys.AUDIO_CHANNEL]),
          autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: true,
          xiaomiBannerDismissed = prefs[Keys.XIAOMI_BANNER_DISMISSED] ?: false,
          xiaomiAutostartConfirmed = prefs[Keys.XIAOMI_AUTOSTART_CONFIRMED] ?: false,
          xiaomiRecentsConfirmed = prefs[Keys.XIAOMI_RECENTS_CONFIRMED] ?: false,
          disabledVoiceTakes = parseDisabledVoiceTakes(prefs),
        )
      }

  suspend fun setMonitoringEnabled(enabled: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.MONITORING_ENABLED] = enabled }
  }

  suspend fun setAnnounceDischarging(enabled: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.ANNOUNCE_DISCHARGING] = enabled }
  }

  suspend fun setAnnounceCharging(enabled: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.ANNOUNCE_CHARGING] = enabled }
  }

  suspend fun setOutputMode(mode: OutputMode) {
    appContext.voltChimeDataStore.edit { it[Keys.OUTPUT_MODE] = mode.storageKey }
  }

  suspend fun setTtsLanguage(language: TtsLanguage) {
    appContext.voltChimeDataStore.edit { it[Keys.TTS_LANGUAGE] = language.storageKey }
  }

  suspend fun setTtsSpeechRate(rate: Float) {
    appContext.voltChimeDataStore.edit { it[Keys.TTS_SPEECH_RATE] = rate.coerceIn(0.5f, 1.8f) }
  }

  suspend fun setTtsPitch(pitch: Float) {
    appContext.voltChimeDataStore.edit { it[Keys.TTS_PITCH] = pitch.coerceIn(0.6f, 1.5f) }
  }

  suspend fun setCustomAudioLabel(label: String?) {
    appContext.voltChimeDataStore.edit { prefs ->
      if (label.isNullOrBlank()) prefs.remove(Keys.CUSTOM_AUDIO_LABEL)
      else prefs[Keys.CUSTOM_AUDIO_LABEL] = label
    }
  }

  suspend fun setActiveVoicePackId(packId: String?) {
    appContext.voltChimeDataStore.edit { prefs ->
      if (packId.isNullOrBlank()) prefs.remove(Keys.ACTIVE_VOICE_PACK_ID)
      else prefs[Keys.ACTIVE_VOICE_PACK_ID] = packId
    }
  }

  suspend fun setVoiceTakeEnabled(packId: String, takeId: String, enabled: Boolean) {
    val key = stringSetPreferencesKey("$DISABLED_TAKES_PREFIX$packId")
    appContext.voltChimeDataStore.edit { prefs ->
      val disabled = prefs[key].orEmpty()
      val updated = if (enabled) disabled - takeId else disabled + takeId
      if (updated.isEmpty()) prefs.remove(key) else prefs[key] = updated
    }
  }

  suspend fun setAppLanguage(language: AppLanguage) {
    writeCachedLocaleTag(appContext, language.tag)
    appContext.voltChimeDataStore.edit { it[Keys.APP_LANGUAGE] = language.tag }
  }

  /**
   * Mirrors [language] into DataStore and the boot-locale cache only when either differs.
   * Returns true when the DataStore value was updated.
   */
  suspend fun syncAppLanguage(language: AppLanguage): Boolean {
    if (readCachedLocaleTag(appContext) != language.tag) {
      writeCachedLocaleTag(appContext, language.tag)
    }
    var changed = false
    appContext.voltChimeDataStore.edit { prefs ->
      if (prefs[Keys.APP_LANGUAGE] != language.tag) {
        prefs[Keys.APP_LANGUAGE] = language.tag
        changed = true
      }
    }
    return changed
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    appContext.voltChimeDataStore.edit { it[Keys.THEME_MODE] = mode.storageKey }
  }

  suspend fun setMuteInSilentOrDnd(muted: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.MUTE_IN_SILENT_OR_DND] = muted }
  }

  suspend fun setAudioChannel(channel: AudioChannel) {
    appContext.voltChimeDataStore.edit { it[Keys.AUDIO_CHANNEL] = channel.storageKey }
  }

  suspend fun setAutoStartOnBoot(enabled: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.AUTO_START_ON_BOOT] = enabled }
  }

  suspend fun dismissXiaomiBanner() {
    appContext.voltChimeDataStore.edit { it[Keys.XIAOMI_BANNER_DISMISSED] = true }
  }

  suspend fun setXiaomiAutostartConfirmed(confirmed: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.XIAOMI_AUTOSTART_CONFIRMED] = confirmed }
  }

  suspend fun setXiaomiRecentsConfirmed(confirmed: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.XIAOMI_RECENTS_CONFIRMED] = confirmed }
  }

  companion object {
    private const val LOCALE_PREFS = "voltchime_locale_cache"
    private const val LOCALE_KEY = "tag"
    private const val DISABLED_TAKES_PREFIX = "disabled_takes_"

    private val LEGACY_PACK_ID_MIGRATIONS =
      mapOf(
        "oby_ja" to "oby_ja_takes",
        "regal_monarch_mimo_v1_with_at" to "regal_monarch_en_takes",
        "regal_monarch_mimo_v1_without_at" to "regal_monarch_en_takes",
        "regal_monarch_mimo_v2_with_at" to "regal_monarch_en_takes",
        "regal_monarch_mimo_v2_without_at" to "regal_monarch_en_takes",
      )

    private fun migrateVoicePackId(packId: String): String =
      LEGACY_PACK_ID_MIGRATIONS[packId] ?: packId

    private fun parseDisabledVoiceTakes(prefs: Preferences): Map<String, Set<String>> =
      prefs.asMap().entries
        .mapNotNull { (key, value) ->
          val name = key.name
          if (!name.startsWith(DISABLED_TAKES_PREFIX)) return@mapNotNull null
          val disabled = (value as? Set<*>)?.filterIsInstance<String>()?.toSet().orEmpty()
          if (disabled.isEmpty()) null
          else name.removePrefix(DISABLED_TAKES_PREFIX) to disabled
        }
        .toMap()

    fun readCachedLocaleTag(context: Context): String? =
      context.getSharedPreferences(LOCALE_PREFS, Context.MODE_PRIVATE).getString(LOCALE_KEY, null)

    fun writeCachedLocaleTag(context: Context, tag: String) {
      context
        .getSharedPreferences(LOCALE_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(LOCALE_KEY, tag)
        .apply()
    }
  }
}
