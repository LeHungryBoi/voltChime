package com.example.domain

val STANDARD_BATTERY_STEPS: List<Int> = listOf(10, 20, 30, 40, 50, 60, 70, 80, 90, 100)

/** Battery step granularity for automatic trigger checks. Voice packs always keep all 10% clips. */
enum class AnnouncementInterval(val percent: Int, val storageKey: String) {
  TEN(10, "10"),
  TWENTY(20, "20");

  val steps: List<Int>
    get() = (percent..100 step percent).toList()

  companion object {
    fun fromKey(key: String?): AnnouncementInterval =
      entries.firstOrNull { it.storageKey == key } ?: TEN
  }
}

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

  /**
   * Builds the System TTS line. Discharge lines are uniform for every level (100% is not special);
   * the only charging-direction override is the optional English line at 100%.
   */
  fun buildPhrase(level: Int, isCharging: Boolean): String {
    val clamped = level.coerceIn(0, 100)
    return when (this) {
      EN -> {
        val word = clamped.toEnglishWords()
        when {
          clamped == 100 && isCharging -> "Battery fully charged, $word percent."
          else -> "Battery at $word percent."
        }
      }
      JA -> "バッテリー残量${clamped.toJapaneseKana()}パーセント"
    }
  }

  companion object {
    fun fromKey(key: String?): TtsLanguage = entries.firstOrNull { it.storageKey == key } ?: EN
  }
}

/**
 * Converts a 0..100 integer into lowercase English words (e.g. 80 -> "eighty", 100 -> "one hundred").
 */
fun Int.toEnglishWords(): String {
  val n = this
  if (n < 0 || n > 100) return n.toString()
  return when (n) {
    0 -> "zero"
    1 -> "one"
    2 -> "two"
    3 -> "three"
    4 -> "four"
    5 -> "five"
    6 -> "six"
    7 -> "seven"
    8 -> "eight"
    9 -> "nine"
    10 -> "ten"
    11 -> "eleven"
    12 -> "twelve"
    13 -> "thirteen"
    14 -> "fourteen"
    15 -> "fifteen"
    16 -> "sixteen"
    17 -> "seventeen"
    18 -> "eighteen"
    19 -> "nineteen"
    20 -> "twenty"
    30 -> "thirty"
    40 -> "forty"
    50 -> "fifty"
    60 -> "sixty"
    70 -> "seventy"
    80 -> "eighty"
    90 -> "ninety"
    100 -> "one hundred"
    else -> {
      val tens = (n / 10) * 10
      val units = n % 10
      val tensWord =
        when (tens) {
          20 -> "twenty"
          30 -> "thirty"
          40 -> "forty"
          50 -> "fifty"
          60 -> "sixty"
          70 -> "seventy"
          80 -> "eighty"
          90 -> "ninety"
          else -> ""
        }
      val unitsWord =
        when (units) {
          1 -> "one"
          2 -> "two"
          3 -> "three"
          4 -> "four"
          5 -> "five"
          6 -> "six"
          7 -> "seven"
          8 -> "eight"
          9 -> "nine"
          else -> ""
        }
      if (tensWord.isNotEmpty() && unitsWord.isNotEmpty()) "$tensWord-$unitsWord" else n.toString()
    }
  }
}

/**
 * Converts a 0..100 integer into hiragana Japanese number words (e.g. 30 -> "さんじゅう", 100 -> "ひゃく").
 * 0 is rendered as "ゼロ" (spoken zero) rather than a numeral.
 */
fun Int.toJapaneseKana(): String {
  val n = this
  if (n < 0 || n > 100) return n.toString()
  if (n == 0) return "ゼロ"
  if (n == 100) return "ひゃく"
  val units =
    when (n % 10) {
      1 -> "いち"
      2 -> "に"
      3 -> "さん"
      4 -> "よん"
      5 -> "ご"
      6 -> "ろく"
      7 -> "なな"
      8 -> "はち"
      9 -> "きゅう"
      else -> ""
    }
  val tens = n / 10
  if (tens == 0) return units
  val tensWord =
    when (tens) {
      1 -> "じゅう"
      2 -> "にじゅう"
      3 -> "さんじゅう"
      4 -> "よんじゅう"
      5 -> "ごじゅう"
      6 -> "ろくじゅう"
      7 -> "ななじゅう"
      8 -> "はちじゅう"
      9 -> "きゅうじゅう"
      else -> ""
    }
  return tensWord + units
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
  val paused: Boolean = false,
  val announcementInterval: AnnouncementInterval = AnnouncementInterval.TEN,
  val announceDischarging: Boolean = true,
  val announceCharging: Boolean = true,
  val outputMode: OutputMode = OutputMode.VOICE_PACK,
  val ttsLanguage: TtsLanguage = TtsLanguage.EN,
  val ttsSpeechRate: Float = 1.0f,
  val ttsPitch: Float = 1.0f,
  val customAudioLabel: String? = null,
  val enabledVoicePackIds: Set<String> = setOf(DEFAULT_BUILTIN_PACK_ID),
  val appLanguage: AppLanguage = AppLanguage.EN,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val muteInSilentOrDnd: Boolean = false,
  val suppressDuringMedia: Boolean = true,
  val suppressDuringCalls: Boolean = true,
  val suppressDuringAlarms: Boolean = true,
  val suppressDuringAssistant: Boolean = true,
  val delayDuringNotification: Boolean = true,
  val audioChannel: AudioChannel = AudioChannel.MEDIA,
  val autoStartOnBoot: Boolean = true,
  val xiaomiBannerDismissed: Boolean = false,
  val xiaomiAutostartConfirmed: Boolean = false,
  val xiaomiRecentsConfirmed: Boolean = false,
  /**
   * Disabled take ids per multi-take voice pack id, keyed by battery level (e.g. 100);
   * absent means every take is enabled for that level.
   */
  val disabledVoiceTakes: Map<String, Map<Int, Set<String>>> = emptyMap(),
) {
  fun disabledTakeIdsFor(packId: String, level: Int): Set<String> =
    disabledVoiceTakes[packId]?.get(level).orEmpty()

  fun isVoicePackEnabled(packId: String): Boolean = packId in enabledVoicePackIds
}

enum class BatteryOptimizationStatus {
  UNRESTRICTED,
  OPTIMIZED,
  RESTRICTED,
}

/**
 * Live verification snapshot for the Xiaomi / HyperOS reliability checklist.
 * Only settings with reliable public Android APIs are auto-verified; Autostart and
 * Recents lock are intentionally manual because HyperOS does not expose them reliably.
 */
data class XiaomiSetupStatus(
  val batteryOptimization: BatteryOptimizationStatus = BatteryOptimizationStatus.OPTIMIZED,
  val notificationsEnabled: Boolean = false,
  val ttsAvailability: TtsAvailability = TtsAvailability.CHECKING,
  val autostartConfirmed: Boolean = false,
  val recentsConfirmed: Boolean = false,
  val lastCheckedAtMs: Long? = null,
) {
  val isBatteryOk: Boolean
    get() = batteryOptimization == BatteryOptimizationStatus.UNRESTRICTED

  val isTtsOk: Boolean
    get() = ttsAvailability == TtsAvailability.AVAILABLE

  val verifiedAutoCount: Int
    get() = listOf(isBatteryOk, notificationsEnabled, isTtsOk).count { it }

  val confirmedManualCount: Int
    get() = listOf(autostartConfirmed, recentsConfirmed).count { it }

  val isCoreSetupComplete: Boolean
    get() = isBatteryOk && notificationsEnabled && isTtsOk && autostartConfirmed
}

data class VoicePackTake(
  val id: String,
  val label: String = "",
  val sub: String = "",
)

data class VoicePackTakeClip(
  val takeId: String,
  val path: String,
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
  val isBuiltIn: Boolean = false,
  val takes: List<VoicePackTake> = emptyList(),
  val takeClips: Map<String, List<VoicePackTakeClip>> = emptyMap(),
) {
  val isMultiTake: Boolean
    get() = takes.isNotEmpty() && takeClips.isNotEmpty()

  val standardCoverageCount: Int
    get() = STANDARD_BATTERY_STEPS.count { hasStandardClip(it) }

  val chargingVariantCount: Int
    get() =
      clips.keys.count { it.endsWith(CHARGING_SUFFIX) } +
        takeClips.keys.count { it.endsWith(CHARGING_SUFFIX) }

  fun hasStandardClip(level: Int): Boolean =
    clips.containsKey(level.toString()) || takeClips.containsKey(level.toString())

  fun hasTakeClip(takeId: String, level: Int): Boolean =
    takeClips[level.toString()]?.any { it.takeId == takeId } == true

  /** True when [level] can play a clip: the single clip, or at least one enabled take clip. */
  fun hasEnabledClip(level: Int, disabledTakeIds: Set<String>): Boolean {
    if (!isMultiTake) return hasStandardClip(level)
    return takes.any { it.id !in disabledTakeIds && hasTakeClip(it.id, level) }
  }

  fun takeLabel(takeId: String): String? = takes.firstOrNull { it.id == takeId }?.label

  /** True when [takeId] still has at least one enabled clip across the 10% preview levels. */
  fun isTakeEnabledAnywhere(takeId: String, disabledByLevel: Map<Int, Set<String>>): Boolean =
    STANDARD_BATTERY_STEPS.any { level ->
      hasTakeClip(takeId, level) && takeId !in disabledByLevel[level].orEmpty()
    }

  /**
   * Resolves the clip for [level]. The discharge clip (`clips["100"]`) is the default/fallback;
   * a charging-direction override (`clips["100_charging"]`, `charging/100.mp3`) is used only while
   * charging. 100% is not special. Multi-take packs resolve through [resolveEnabledTakeClips].
   */
  fun resolveClipPath(level: Int, isCharging: Boolean): String? {
    if (isCharging) {
      clips["${level}$CHARGING_SUFFIX"]?.let { return it }
    }
    return clips[level.toString()]
  }

  /**
   * Returns one clip per enabled take for [level], in declared take order. While charging, a take's
   * charging-direction clip is preferred over its discharge clip. Takes that are disabled, or that
   * have no clip for this level, are omitted.
   */
  fun resolveEnabledTakeClips(
    level: Int,
    isCharging: Boolean,
    disabledTakeIds: Set<String>,
  ): List<VoicePackTakeClip> {
    val keys = levelKeys(level, isCharging)
    return takes.mapNotNull { take ->
      if (take.id in disabledTakeIds) return@mapNotNull null
      val path =
        keys.firstNotNullOfOrNull { key ->
          takeClips[key]?.firstOrNull { it.takeId == take.id }?.path
        } ?: return@mapNotNull null
      VoicePackTakeClip(take.id, path)
    }
  }

  /** Resolves a specific take's clip for [level], ignoring enabled/disabled state. */
  fun resolveTakeClipPath(level: Int, isCharging: Boolean, takeId: String): String? =
    levelKeys(level, isCharging).firstNotNullOfOrNull { key ->
      takeClips[key]?.firstOrNull { it.takeId == takeId }?.path
    }

  private fun levelKeys(level: Int, isCharging: Boolean): List<String> =
    if (isCharging) listOf("$level$CHARGING_SUFFIX", level.toString())
    else listOf(level.toString())

  companion object {
    const val CHARGING_SUFFIX = "_charging"
  }
}

const val DEFAULT_BUILTIN_PACK_ID = "default_en"

const val GITHUB_REPO_URL = "https://github.com/LeHungryBoi/voltChime"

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

/** The voice-pack clip currently being previewed or announced (used for UI playback indicators). */
data class ActiveVoicePlayback(
  val packId: String,
  val level: Int,
  val takeId: String? = null,
  val isPreview: Boolean = false,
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
