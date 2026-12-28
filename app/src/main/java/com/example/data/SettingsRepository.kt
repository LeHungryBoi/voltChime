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
import com.example.domain.AnnouncementInterval
import com.example.domain.AppLanguage
import com.example.domain.AppSettings
import com.example.domain.AudioChannel
import com.example.domain.DEFAULT_BUILTIN_PACK_ID
import com.example.domain.OutputMode
import com.example.domain.STANDARD_BATTERY_STEPS
import com.example.domain.ThemeMode
import com.example.domain.TtsLanguage
import com.example.domain.UiSkin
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
    val PAUSED = booleanPreferencesKey("paused")
    val ANNOUNCEMENT_INTERVAL = stringPreferencesKey("announcement_interval")
    val ANNOUNCE_DISCHARGING = booleanPreferencesKey("announce_discharging")
    val ANNOUNCE_CHARGING = booleanPreferencesKey("announce_charging")
    val OUTPUT_MODE = stringPreferencesKey("output_mode")
    val TTS_LANGUAGE = stringPreferencesKey("tts_language")
    val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
    val TTS_PITCH = floatPreferencesKey("tts_pitch")
    val CUSTOM_AUDIO_LABEL = stringPreferencesKey("custom_audio_label")
    val ENABLED_VOICE_PACK_IDS = stringSetPreferencesKey("enabled_voice_pack_ids")
    val LEGACY_ACTIVE_VOICE_PACK_ID = stringPreferencesKey("active_voice_pack_id")
    val APP_LANGUAGE = stringPreferencesKey("app_language")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val UI_SKIN = stringPreferencesKey("ui_skin")
    val MUTE_IN_SILENT_OR_DND = booleanPreferencesKey("mute_in_silent_or_dnd")
    val ANNOUNCE_ONLY_WHEN_LOCKED = booleanPreferencesKey("announce_only_when_locked")
    val SUPPRESS_DURING_MEDIA = booleanPreferencesKey("suppress_during_media")
    val SUPPRESS_DURING_CALLS = booleanPreferencesKey("suppress_during_calls")
    val SUPPRESS_DURING_ALARMS = booleanPreferencesKey("suppress_during_alarms")
    val SUPPRESS_DURING_ASSISTANT = booleanPreferencesKey("suppress_during_assistant")
    val DELAY_DURING_NOTIFICATION = booleanPreferencesKey("delay_during_notification")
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
          paused = prefs[Keys.PAUSED] ?: false,
          announcementInterval = AnnouncementInterval.fromKey(prefs[Keys.ANNOUNCEMENT_INTERVAL]),
          announceDischarging = prefs[Keys.ANNOUNCE_DISCHARGING] ?: true,
          announceCharging = prefs[Keys.ANNOUNCE_CHARGING] ?: true,
          outputMode = prefs[Keys.OUTPUT_MODE]?.let(OutputMode::fromKey) ?: OutputMode.VOICE_PACK,
          ttsLanguage = TtsLanguage.fromKey(prefs[Keys.TTS_LANGUAGE]),
          ttsSpeechRate = (prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f).coerceIn(0.5f, 1.8f),
          ttsPitch = (prefs[Keys.TTS_PITCH] ?: 1.0f).coerceIn(0.6f, 1.5f),
          customAudioLabel = prefs[Keys.CUSTOM_AUDIO_LABEL],
          enabledVoicePackIds = readEnabledVoicePackIds(prefs),
          appLanguage = AppLanguage.fromTag(prefs[Keys.APP_LANGUAGE] ?: readCachedLocaleTag(appContext)),
          themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
          uiSkin = UiSkin.fromKey(prefs[Keys.UI_SKIN]),
          muteInSilentOrDnd = prefs[Keys.MUTE_IN_SILENT_OR_DND] ?: false,
          announceOnlyWhenLocked = prefs[Keys.ANNOUNCE_ONLY_WHEN_LOCKED] ?: false,
          suppressDuringMedia = prefs[Keys.SUPPRESS_DURING_MEDIA] ?: true,
          suppressDuringCalls = prefs[Keys.SUPPRESS_DURING_CALLS] ?: true,
          suppressDuringAlarms = prefs[Keys.SUPPRESS_DURING_ALARMS] ?: true,
          suppressDuringAssistant = prefs[Keys.SUPPRESS_DURING_ASSISTANT] ?: true,
          delayDuringNotification = prefs[Keys.DELAY_DURING_NOTIFICATION] ?: true,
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

  /**
   * Pauses/resumes automatic announcements. The Quick Settings tile reads and writes the
   * mirrored SharedPreferences cache synchronously, so keep both stores in sync here.
   */
  suspend fun setPaused(paused: Boolean) {
    writeCachedPaused(appContext, paused)
    appContext.voltChimeDataStore.edit { it[Keys.PAUSED] = paused }
  }

  suspend fun setAnnouncementInterval(interval: AnnouncementInterval) {
    appContext.voltChimeDataStore.edit { it[Keys.ANNOUNCEMENT_INTERVAL] = interval.storageKey }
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

  /**
   * Enables or disables one voice pack for random selection. Multiple packs may be enabled at
   * once; an empty set is valid and makes Voice Pack mode fall back to System TTS.
   */
  suspend fun setVoicePackEnabled(packId: String, enabled: Boolean) {
    if (packId.isBlank()) return
    val normalized = migrateVoicePackId(packId)
    appContext.voltChimeDataStore.edit { prefs ->
      val enabledIds = readEnabledVoicePackIds(prefs).toMutableSet()
      if (enabled) enabledIds.add(normalized) else enabledIds.remove(normalized)
      prefs[Keys.ENABLED_VOICE_PACK_IDS] = enabledIds
      prefs.remove(Keys.LEGACY_ACTIVE_VOICE_PACK_ID)
    }
  }

  suspend fun setVoiceTakeEnabled(packId: String, level: Int, takeId: String, enabled: Boolean) {
    editDisabledTokens(packId) { disabled ->
      if (enabled) {
        disabled[level]?.let { ids ->
          ids.remove(takeId)
          if (ids.isEmpty()) disabled.remove(level)
        }
      } else {
        disabled.getOrPut(level) { mutableSetOf() }.add(takeId)
      }
    }
  }

  suspend fun setVoiceTakeEnabledAllLevels(packId: String, takeId: String, enabled: Boolean) {
    editDisabledTokens(packId) { disabled ->
      if (enabled) {
        disabled.values.forEach { it.remove(takeId) }
        disabled.entries.removeAll { it.value.isEmpty() }
      } else {
        ALL_TAKE_LEVELS.forEach { level ->
          disabled.getOrPut(level) { mutableSetOf() }.add(takeId)
        }
      }
    }
  }

  private suspend fun editDisabledTokens(
    packId: String,
    transform: (MutableMap<Int, MutableSet<String>>) -> Unit,
  ) {
    val key = stringSetPreferencesKey("$DISABLED_TAKES_PREFIX$packId")
    appContext.voltChimeDataStore.edit { prefs ->
      val disabled = mutableMapOf<Int, MutableSet<String>>()
      decodeDisabledTokens(prefs[key].orEmpty()).forEach { (level, ids) ->
        disabled[level] = ids.toMutableSet()
      }
      transform(disabled)
      val updated =
        disabled.entries
          .flatMap { (level, ids) -> ids.map { "$level$LEVEL_TAKE_SEPARATOR$it" } }
          .toSet()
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

  suspend fun setUiSkin(skin: UiSkin) {
    appContext.voltChimeDataStore.edit { it[Keys.UI_SKIN] = skin.storageKey }
  }

  suspend fun setMuteInSilentOrDnd(muted: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.MUTE_IN_SILENT_OR_DND] = muted }
  }

  suspend fun setAnnounceOnlyWhenLocked(enabled: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.ANNOUNCE_ONLY_WHEN_LOCKED] = enabled }
  }

  suspend fun setSuppressDuringMedia(enabled: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.SUPPRESS_DURING_MEDIA] = enabled }
  }

  suspend fun setSuppressDuringCalls(enabled: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.SUPPRESS_DURING_CALLS] = enabled }
  }

  suspend fun setSuppressDuringAlarms(enabled: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.SUPPRESS_DURING_ALARMS] = enabled }
  }

  suspend fun setSuppressDuringAssistant(enabled: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.SUPPRESS_DURING_ASSISTANT] = enabled }
  }

  suspend fun setDelayDuringNotification(enabled: Boolean) {
    appContext.voltChimeDataStore.edit { it[Keys.DELAY_DURING_NOTIFICATION] = enabled }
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
    private const val TILE_PREFS = "voltchime_tile_cache"
    private const val PAUSED_KEY = "paused"
    private const val DISABLED_TAKES_PREFIX = "disabled_takes_"
    private const val LEVEL_TAKE_SEPARATOR = ":"
    private val ALL_TAKE_LEVELS = listOf(0) + STANDARD_BATTERY_STEPS

    private val LEGACY_PACK_ID_MIGRATIONS =
      mapOf(
        "oby_ja" to "oby_ja_takes",
        "oby_en" to "mouthbreather_en",
        "regal_monarch_mimo_v1_with_at" to "regal_monarch_en_takes",
        "regal_monarch_mimo_v1_without_at" to "regal_monarch_en_takes",
        "regal_monarch_mimo_v2_with_at" to "regal_monarch_en_takes",
        "regal_monarch_mimo_v2_without_at" to "regal_monarch_en_takes",
      )

    private fun migrateVoicePackId(packId: String): String =
      LEGACY_PACK_ID_MIGRATIONS[packId] ?: packId

    /**
     * Reads enabled pack ids from the multi-select set, migrating the old single
     * `active_voice_pack_id` preference (or the built-in default) on first launch.
     */
    private fun readEnabledVoicePackIds(prefs: Preferences): Set<String> {
      prefs[Keys.ENABLED_VOICE_PACK_IDS]?.let { stored ->
        return stored.map { migrateVoicePackId(it) }.filter { it.isNotBlank() }.toSet()
      }
      val legacyId = prefs[Keys.LEGACY_ACTIVE_VOICE_PACK_ID] ?: DEFAULT_BUILTIN_PACK_ID
      return setOf(migrateVoicePackId(legacyId))
    }

    private fun parseDisabledVoiceTakes(prefs: Preferences): Map<String, Map<Int, Set<String>>> =
      prefs.asMap().entries
        .mapNotNull { (key, value) ->
          val name = key.name
          if (!name.startsWith(DISABLED_TAKES_PREFIX)) return@mapNotNull null
          val raw = (value as? Set<*>)?.filterIsInstance<String>().orEmpty()
          val perLevel = decodeDisabledTokens(raw)
          if (perLevel.isEmpty()) null
          else name.removePrefix(DISABLED_TAKES_PREFIX) to perLevel
        }
        .toMap()

    /**
     * Decodes stored `level:takeId` tokens into per-level disabled sets. Legacy bare take ids
     * (from the former whole-take switches) apply to every level until rewritten.
     */
    private fun decodeDisabledTokens(raw: Collection<String>): Map<Int, Set<String>> {
      val perLevel = linkedMapOf<Int, MutableSet<String>>()
      raw.forEach { token ->
        val sep = token.indexOf(LEVEL_TAKE_SEPARATOR)
        if (sep > 0) {
          val level = token.substring(0, sep).toIntOrNull()
          val takeId = token.substring(sep + LEVEL_TAKE_SEPARATOR.length)
          if (level != null && takeId.isNotBlank()) {
            perLevel.getOrPut(level) { mutableSetOf() }.add(takeId)
          }
        } else if (token.isNotBlank()) {
          ALL_TAKE_LEVELS.forEach { level ->
            perLevel.getOrPut(level) { mutableSetOf() }.add(token)
          }
        }
      }
      return perLevel.mapValues { it.value.toSet() }
    }

    fun readCachedLocaleTag(context: Context): String? =
      context.getSharedPreferences(LOCALE_PREFS, Context.MODE_PRIVATE).getString(LOCALE_KEY, null)

    fun writeCachedLocaleTag(context: Context, tag: String) {
      context
        .getSharedPreferences(LOCALE_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(LOCALE_KEY, tag)
        .apply()
    }

    fun readCachedPaused(context: Context): Boolean =
      context.getSharedPreferences(TILE_PREFS, Context.MODE_PRIVATE).getBoolean(PAUSED_KEY, false)

    fun writeCachedPaused(context: Context, paused: Boolean) {
      context
        .getSharedPreferences(TILE_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(PAUSED_KEY, paused)
        .apply()
    }
  }
}
