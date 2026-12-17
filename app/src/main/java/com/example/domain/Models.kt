package com.example.domain

val STANDARD_BATTERY_STEPS: List<Int> = listOf(10, 20, 30, 40, 50, 60, 70, 80, 90, 100)

enum class OutputMode(val storageKey: String) {
  TTS("tts"),
  AUDIO_FILE("audio_file"),
  VOICE_PACK("voice_pack");

  companion object {
    fun fromKey(key: String?): OutputMode = entries.firstOrNull { it.storageKey == key } ?: TTS
  }
}

enum class TtsLanguage(val storageKey: String, val localeTag: String) {
  EN("en", "en-US"),
  JA("ja", "ja-JP");

  fun buildPhrase(level: Int, isCharging: Boolean): String {
    val clamped = level.coerceIn(0, 100)
    return when (this) {
      EN ->
        when {
          clamped == 100 && isCharging -> "Battery fully charged, 100 percent."
          else -> "Battery at $clamped percent."
        }
      JA ->
        when {
          clamped == 100 && isCharging -> "充電完了、100パーセントです。"
          else -> "バッテリー残量は${clamped}パーセントです。"
        }
    }
  }

  companion object {
    fun fromKey(key: String?): TtsLanguage = entries.firstOrNull { it.storageKey == key } ?: EN
  }
}

enum class AppLanguage(val tag: String, val nativeLabel: String) {
  EN("en", "English"),
  ZH_CN("zh-CN", "简体中文"),
  ZH_TW("zh-TW", "繁體中文");

  companion object {
    fun fromTag(tag: String?): AppLanguage {
      if (tag.isNullOrBlank()) return EN
      val normalized = tag.replace('_', '-').lowercase()
      return when {
        normalized.startsWith("zh-hant") ||
          normalized.startsWith("zh-tw") ||
          normalized.startsWith("zh-hk") ||
          normalized.startsWith("zh-mo") -> ZH_TW
        normalized.startsWith("zh") -> ZH_CN
        else -> EN
      }
    }
  }
}

enum class AudioChannel(val storageKey: String) {
  MEDIA("media"),
  NOTIFICATION("notification");

  companion object {
    fun fromKey(key: String?): AudioChannel = entries.firstOrNull { it.storageKey == key } ?: MEDIA
  }
}

enum class ThemeMode(val storageKey: String) {
  SYSTEM("system"),
  LIGHT("light"),
  DARK("dark");

  companion object {
    fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.storageKey == key } ?: SYSTEM
  }
}

enum class TtsAvailability {
  CHECKING,
  AVAILABLE,
  MISSING_DATA,
  UNAVAILABLE,
}

data class AppSettings(
  val monitoringEnabled: Boolean = false,
  val announceDischarging: Boolean = true,
  val announceCharging: Boolean = false,
  val outputMode: OutputMode = OutputMode.TTS,
  val ttsLanguage: TtsLanguage = TtsLanguage.EN,
  val ttsSpeechRate: Float = 1.0f,
  val ttsPitch: Float = 1.0f,
  val customAudioLabel: String? = null,
  val activeVoicePackId: String? = null,
  val appLanguage: AppLanguage = AppLanguage.EN,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val muteInSilentOrDnd: Boolean = true,
  val audioChannel: AudioChannel = AudioChannel.MEDIA,
  val autoStartOnBoot: Boolean = false,
  val xiaomiBannerDismissed: Boolean = false,
)

data class VoicePack(
  val id: String,
  val name: String,
  val author: String,
  val version: String,
  val language: String,
  val description: String,
  val clips: Map<String, String>,
  val sizeBytes: Long,
  val importedAtEpochMs: Long,
) {
  val standardCoverageCount: Int
    get() = STANDARD_BATTERY_STEPS.count { clips.containsKey(it.toString()) }

  val chargingVariantCount: Int
    get() = clips.keys.count { it.endsWith(CHARGING_SUFFIX) }

  fun hasStandardClip(level: Int): Boolean = clips.containsKey(level.toString())

  fun resolveClipPath(level: Int, isCharging: Boolean): String? {
    if (isCharging) {
      clips["${level}$CHARGING_SUFFIX"]?.let { return it }
    }
    return clips[level.toString()]
  }

  companion object {
    const val CHARGING_SUFFIX = "_charging"
  }
}

enum class VoicePackImportError {
  INVALID_ZIP,
  MISSING_MANIFEST,
  BAD_MANIFEST,
  UNSAFE_PATH,
  TOO_LARGE,
  NO_AUDIO_FILES,
}

sealed interface VoicePackImportResult {
  data class Success(val pack: VoicePack) : VoicePackImportResult
  data class Failure(val error: VoicePackImportError) : VoicePackImportResult
}

data class BatterySnapshot(
  val level: Int? = null,
  val isCharging: Boolean = false,
  val isFull: Boolean = false,
  val serviceRunning: Boolean = false,
  val lastAnnouncedLevel: Int? = null,
)

data class AnnouncementEvent(
  val id: Long,
  val timestampMs: Long,
  val level: Int,
  val isCharging: Boolean,
  val sourceLabel: String,
  val isPreview: Boolean,
  val usedTtsFallback: Boolean,
  val wasMuted: Boolean,
)

enum class AppTab {
  MONITOR,
  VOICES,
  SETTINGS,
}
