package com.example.audio

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.R
import com.example.data.CustomAudioStore
import com.example.data.VoicePackRepository
import com.example.domain.ActiveVoicePlayback
import com.example.domain.AppSettings
import com.example.domain.AudioChannel
import com.example.domain.BatteryStateBus
import com.example.domain.OutputMode
import com.example.domain.TtsAvailability
import com.example.domain.TtsLanguage
import com.example.domain.VoicePack
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Coordinates battery announcements across Android System TTS, the user's single default
 * audio file (or bundled hardware chime), and imported voice packs (with automatic TTS
 * fallback when a step clip is missing). Handles transient audio ducking and Silent/DND checks.
 */
class AnnouncementCoordinator(
  private val appContext: Context,
  private val customAudioStore: CustomAudioStore,
  private val voicePackRepository: VoicePackRepository,
  private val batteryStateBus: BatteryStateBus,
) {
  private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  private val notificationManager =
    appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

  private val lock = Any()
  private var tts: TextToSpeech? = null
  private var ttsReady = false
  private var ttsFailed = false
  private var ttsInitializing = false
  private val pendingTtsTasks = CopyOnWriteArrayList<() -> Unit>()

  private var mediaPlayer: MediaPlayer? = null
  private var activeFocusRequest: AudioFocusRequest? = null

  private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
  private val playbackWakeLock =
    powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "VoltChime:Announcement").apply {
      setReferenceCounted(false)
    }

  private val _ttsAvailability = MutableStateFlow(TtsAvailability.CHECKING)
  val ttsAvailability: StateFlow<TtsAvailability> = _ttsAvailability.asStateFlow()

  private var lastCheckedLanguage: TtsLanguage = TtsLanguage.EN
  private val lastTakeIdByKey = ConcurrentHashMap<String, String>()
  private val lastPackIdByKey = ConcurrentHashMap<String, String>()
  private var playbackGeneration = 0L

  private val _activeVoicePlayback = MutableStateFlow<ActiveVoicePlayback?>(null)
  val activeVoicePlayback: StateFlow<ActiveVoicePlayback?> = _activeVoicePlayback.asStateFlow()

  fun warmUpAndCheck(language: TtsLanguage) {
    lastCheckedLanguage = language
    if (ttsFailed) {
      _ttsAvailability.value = TtsAvailability.UNAVAILABLE
      return
    }
    if (ttsReady) {
      _ttsAvailability.value = queryLanguageAvailability(language)
      return
    }
    _ttsAvailability.value = TtsAvailability.CHECKING
    ensureTtsInitialized {
      _ttsAvailability.value = queryLanguageAvailability(lastCheckedLanguage)
    }
  }

  /**
   * Tears down and recreates the TextToSpeech binding so engine swaps or newly downloaded
   * language packs chosen in Android TTS settings are detected immediately on return.
   */
  fun rebindAndCheck(language: TtsLanguage) {
    lastCheckedLanguage = language
    synchronized(lock) {
      runCatching { tts?.stop() }
      runCatching { tts?.shutdown() }
      tts = null
      ttsReady = false
      ttsFailed = false
      ttsInitializing = false
      pendingTtsTasks.clear()
    }
    _ttsAvailability.value = TtsAvailability.CHECKING
    ensureTtsInitialized {
      _ttsAvailability.value = queryLanguageAvailability(lastCheckedLanguage)
    }
  }

  fun isSilentOrDndActive(): Boolean {
    val ringerMuted = audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL
    val dndActive =
      notificationManager.currentInterruptionFilter !=
        NotificationManager.INTERRUPTION_FILTER_ALL &&
        notificationManager.currentInterruptionFilter !=
          NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    return ringerMuted || dndActive
  }

  /**
   * Executes an announcement according to [settings].
   * Previews bypass the Silent/DND mute gate so the user can always verify sound immediately.
   * Returns true if playback started or was queued, false if TTS is unavailable.
   */
  fun announce(
    level: Int,
    isCharging: Boolean,
    settings: AppSettings,
    isPreview: Boolean,
    overridePackId: String? = null,
    overrideMode: OutputMode? = null,
    overrideTakeId: String? = null,
  ): Boolean {
    val mode = overrideMode ?: settings.outputMode
    if (!isPreview && settings.muteInSilentOrDnd && isSilentOrDndActive()) {
      batteryStateBus.recordEvent(
        level = level,
        isCharging = isCharging,
        sourceLabel = describeMode(mode, settings, overridePackId),
        isPreview = false,
        usedTtsFallback = false,
        wasMuted = true,
      )
      return true
    }

    stopCurrentPlayback()
    val generation = ++playbackGeneration
    // Keep the CPU awake until TTS initialization / playback actually finishes. This matters
    // for automatic alerts that fire while the screen is off and the process was just restarted.
    acquirePlaybackWakeLock()

    return when (mode) {
      OutputMode.TTS -> {
        val label = "TTS (${settings.ttsLanguage.name})"
        batteryStateBus.recordEvent(
          level = level,
          isCharging = isCharging,
          sourceLabel = label,
          isPreview = isPreview,
          usedTtsFallback = false,
          wasMuted = false,
        )
        val started = speakWithTts(level, isCharging, settings)
        if (!started) releasePlaybackWakeLock()
        started
      }
      OutputMode.AUDIO_FILE -> {
        val customFile = customAudioStore.getActiveCustomFile()
        val label =
          if (customFile != null) settings.customAudioLabel ?: customFile.name
          else appContext.getString(R.string.voices_file_builtin)
        batteryStateBus.recordEvent(
          level = level,
          isCharging = isCharging,
          sourceLabel = label,
          isPreview = isPreview,
          usedTtsFallback = false,
          wasMuted = false,
        )
        val started = playAudioFileOrBundled(customFile, settings.audioChannel, generation)
        if (!started) releasePlaybackWakeLock()
        started
      }
      OutputMode.VOICE_PACK -> {
        val resolved =
          resolveVoicePackAnnouncement(
            level = level,
            isCharging = isCharging,
            settings = settings,
            overridePackId = overridePackId,
            overrideTakeId = overrideTakeId,
          )
        if (resolved != null) {
          val sourceLabel =
            resolved.takeLabel?.takeIf { it.isNotBlank() }?.let { "${resolved.pack.name} · $it" }
              ?: resolved.pack.name
          batteryStateBus.recordEvent(
            level = level,
            isCharging = isCharging,
            sourceLabel = sourceLabel,
            isPreview = isPreview,
            usedTtsFallback = false,
            wasMuted = false,
          )
          _activeVoicePlayback.value =
            ActiveVoicePlayback(
              packId = resolved.pack.id,
              level = level,
              takeId = resolved.takeId,
              isPreview = isPreview,
            )
          val started = playVoicePackClip(resolved.clipPath, settings.audioChannel, generation)
          if (!started) {
            _activeVoicePlayback.value = null
            releasePlaybackWakeLock()
          }
          started
        } else {
          // Confirmed preference: fall back to System TTS when every enabled pack/clip is missing.
          val fallbackPack =
            overridePackId?.let { voicePackRepository.findByIdSync(it) }
              ?: settings.enabledVoicePackIds.firstNotNullOfOrNull {
                voicePackRepository.findByIdSync(it)
              }
          val label = fallbackPack?.name ?: "TTS (${settings.ttsLanguage.name})"
          batteryStateBus.recordEvent(
            level = level,
            isCharging = isCharging,
            sourceLabel = label,
            isPreview = isPreview,
            usedTtsFallback = true,
            wasMuted = false,
          )
          val started = speakWithTts(level, isCharging, settings)
          if (!started) releasePlaybackWakeLock()
          started
        }
      }
    }
  }

  private data class ResolvedPackClip(
    val path: String,
    val takeId: String?,
    val takeLabel: String?,
  )

  private data class ResolvedPackAnnouncement(
    val pack: VoicePack,
    val clipPath: String,
    val takeId: String?,
    val takeLabel: String?,
  )

  /**
   * Resolves the voice pack clip for this announcement. An explicit preview/override pack wins;
   * otherwise a random enabled pack that can actually play [level] is chosen, avoiding an
   * immediate repeat of the last pack used for the same direction/level when alternatives exist.
   */
  private fun resolveVoicePackAnnouncement(
    level: Int,
    isCharging: Boolean,
    settings: AppSettings,
    overridePackId: String?,
    overrideTakeId: String?,
  ): ResolvedPackAnnouncement? {
    if (overridePackId != null) {
      val pack = voicePackRepository.findByIdSync(overridePackId) ?: return null
      val clip = resolvePackClip(pack, level, isCharging, overrideTakeId, settings) ?: return null
      return ResolvedPackAnnouncement(pack, clip.path, clip.takeId, clip.takeLabel)
    }
    val candidates =
      settings.enabledVoicePackIds.mapNotNull { packId ->
        val pack = voicePackRepository.findByIdSync(packId) ?: return@mapNotNull null
        if (!packCanResolveLevel(pack, level, isCharging, settings)) return@mapNotNull null
        pack
      }
    if (candidates.isEmpty()) return null
    val key = "${if (isCharging) "c" else "d"}:$level"
    val lastPackId = lastPackIdByKey[key]
    val pool = candidates.filter { it.id != lastPackId }.ifEmpty { candidates }
    val chosen = pool.random()
    val clip = resolvePackClip(chosen, level, isCharging, null, settings) ?: return null
    lastPackIdByKey[key] = chosen.id
    return ResolvedPackAnnouncement(chosen, clip.path, clip.takeId, clip.takeLabel)
  }

  private fun packCanResolveLevel(
    pack: VoicePack,
    level: Int,
    isCharging: Boolean,
    settings: AppSettings,
  ): Boolean {
    if (!pack.isMultiTake) {
      val path = pack.resolveClipPath(level, isCharging) ?: return false
      return isClipAvailable(path)
    }
    val disabledTakeIds = settings.disabledTakeIdsFor(pack.id, level)
    return pack
      .resolveEnabledTakeClips(level, isCharging, disabledTakeIds)
      .any { isClipAvailable(it.path) }
  }

  /**
   * Resolves which clip to play for a voice pack. Regular packs use their single clip map;
   * multi-take packs honor [overrideTakeId] when auditioning, otherwise pick a random enabled
   * take that has a clip for [level], avoiding an immediate repeat of the last take played there.
   */
  private fun resolvePackClip(
    pack: VoicePack?,
    level: Int,
    isCharging: Boolean,
    overrideTakeId: String?,
    settings: AppSettings,
  ): ResolvedPackClip? {
    if (pack == null) return null
    if (!pack.isMultiTake) {
      val path = pack.resolveClipPath(level, isCharging) ?: return null
      return ResolvedPackClip(path, null, null)
    }
    if (overrideTakeId != null) {
      val path = pack.resolveTakeClipPath(level, isCharging, overrideTakeId) ?: return null
      return ResolvedPackClip(path, overrideTakeId, pack.takeLabel(overrideTakeId))
    }
    val disabledTakeIds = settings.disabledTakeIdsFor(pack.id, level)
    val available =
      pack
        .resolveEnabledTakeClips(level, isCharging, disabledTakeIds)
        .filter { isClipAvailable(it.path) }
    if (available.isEmpty()) return null
    val key = "${pack.id}:${if (isCharging) "c" else "d"}:$level"
    val lastTakeId = lastTakeIdByKey[key]
    val pool = available.filter { it.takeId != lastTakeId }.ifEmpty { available }
    val chosen = pool.random()
    lastTakeIdByKey[key] = chosen.takeId
    return ResolvedPackClip(chosen.path, chosen.takeId, pack.takeLabel(chosen.takeId))
  }

  private fun describeMode(mode: OutputMode, settings: AppSettings, overridePackId: String?): String {
    return when (mode) {
      OutputMode.TTS -> "TTS (${settings.ttsLanguage.name})"
      OutputMode.AUDIO_FILE ->
        settings.customAudioLabel ?: appContext.getString(R.string.voices_file_builtin)
      OutputMode.VOICE_PACK -> {
        val pack =
          overridePackId?.let { voicePackRepository.findByIdSync(it) }
            ?: settings.enabledVoicePackIds.firstNotNullOfOrNull {
              voicePackRepository.findByIdSync(it)
            }
        pack?.name ?: "TTS (${settings.ttsLanguage.name})"
      }
    }
  }

  private fun speakWithTts(level: Int, isCharging: Boolean, settings: AppSettings): Boolean {
    if (ttsFailed) {
      _ttsAvailability.value = TtsAvailability.UNAVAILABLE
      return false
    }
    val phrase = settings.ttsLanguage.buildPhrase(level, isCharging)
    val locale = Locale.forLanguageTag(settings.ttsLanguage.localeTag)
    val attrs = buildAudioAttributes(settings.audioChannel)

    val action: () -> Unit = {
      val engine = tts
      if (engine != null && ttsReady) {
        engine.setAudioAttributes(attrs)
        engine.setLanguage(locale)
        engine.setSpeechRate(settings.ttsSpeechRate)
        engine.setPitch(settings.ttsPitch)
        requestTransientDuckFocus(attrs)
        val params = Bundle().apply {
          putInt(
            TextToSpeech.Engine.KEY_PARAM_STREAM,
            if (settings.audioChannel == AudioChannel.MEDIA) AudioManager.STREAM_MUSIC
            else AudioManager.STREAM_NOTIFICATION,
          )
        }
        engine.speak(phrase, TextToSpeech.QUEUE_FLUSH, params, "vc_${UUID.randomUUID()}")
      }
    }

    if (ttsReady) {
      action()
    } else {
      ensureTtsInitialized(action)
    }
    return true
  }

  private fun isClipAvailable(clipPath: String): Boolean {
    if (clipPath.startsWith(VoicePackRepository.ASSET_URI_PREFIX)) return true
    val file = File(clipPath)
    return file.isFile && file.length() > 0L
  }

  private fun playVoicePackClip(clipPath: String, channel: AudioChannel, generation: Long): Boolean {
    if (clipPath.startsWith(VoicePackRepository.ASSET_URI_PREFIX)) {
      val assetPath = clipPath.removePrefix(VoicePackRepository.ASSET_URI_PREFIX)
      return playAssetAudio(assetPath, channel, generation)
    }
    return playAudioFileOrBundled(File(clipPath), channel, generation)
  }

  private fun playAssetAudio(assetPath: String, channel: AudioChannel, generation: Long): Boolean {
    val attrs = buildAudioAttributes(channel)
    return runCatching {
        requestTransientDuckFocus(attrs)
        val player = MediaPlayer()
        player.setAudioAttributes(attrs)
        val openedDirect =
          runCatching {
              appContext.assets.openFd(assetPath).use { afd ->
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
              }
            }
            .isSuccess
        if (!openedDirect) {
          val cacheDir = File(appContext.cacheDir, "builtin_clips").apply { mkdirs() }
          val cached = File(cacheDir, assetPath.replace('/', '_'))
          if (!cached.isFile || cached.length() == 0L) {
            appContext.assets.open(assetPath).use { input ->
              cached.outputStream().use { out -> input.copyTo(out) }
            }
          }
          player.setDataSource(cached.absolutePath)
        }
        player.setOnCompletionListener { mp ->
          releasePlayer(mp)
          finishPlayback(generation)
        }
        player.setOnErrorListener { mp, _, _ ->
          releasePlayer(mp)
          finishPlayback(generation)
          true
        }
        player.setOnPreparedListener { it.start() }
        synchronized(lock) { mediaPlayer = player }
        player.prepareAsync()
        true
      }
      .getOrElse {
        abandonFocus()
        releasePlaybackWakeLock()
        false
      }
  }

  private fun playAudioFileOrBundled(file: File?, channel: AudioChannel, generation: Long): Boolean {
    val attrs = buildAudioAttributes(channel)
    return runCatching {
        requestTransientDuckFocus(attrs)
        val player = MediaPlayer()
        player.setAudioAttributes(attrs)
        if (file != null) {
          player.setDataSource(file.absolutePath)
        } else {
          val afd = appContext.resources.openRawResourceFd(R.raw.chime_default)
          afd.use { player.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
        }
        player.setOnCompletionListener { mp ->
          releasePlayer(mp)
          finishPlayback(generation)
        }
        player.setOnErrorListener { mp, _, _ ->
          releasePlayer(mp)
          finishPlayback(generation)
          true
        }
        player.setOnPreparedListener { it.start() }
        synchronized(lock) { mediaPlayer = player }
        player.prepareAsync()
        true
      }
              .getOrElse {
        abandonFocus()
        releasePlaybackWakeLock()
        false
      }
  }

  private fun finishPlayback(generation: Long) {
    if (generation != playbackGeneration) return
    abandonFocus()
    releasePlaybackWakeLock()
    _activeVoicePlayback.value = null
  }

  private fun ensureTtsInitialized(onReady: () -> Unit) {
    pendingTtsTasks.add(onReady)
    synchronized(lock) {
      if (ttsInitializing || ttsReady || ttsFailed) return
      ttsInitializing = true
    }
    tts =
      TextToSpeech(appContext) { status ->
        synchronized(lock) {
          ttsInitializing = false
          if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.setOnUtteranceProgressListener(
              object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                  abandonFocus()
                  releasePlaybackWakeLock()
                }
                @Deprecated("Deprecated in API 21")
                override fun onError(utteranceId: String?) {
                  abandonFocus()
                  releasePlaybackWakeLock()
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                  abandonFocus()
                  releasePlaybackWakeLock()
                }
              }
            )
          } else {
            ttsFailed = true
            _ttsAvailability.value = TtsAvailability.UNAVAILABLE
            releasePlaybackWakeLock()
          }
        }
        val tasks = pendingTtsTasks.toList()
        pendingTtsTasks.clear()
        if (ttsReady) {
          _ttsAvailability.value = queryLanguageAvailability(lastCheckedLanguage)
          tasks.forEach { runCatching(it) }
        }
      }
  }

  private fun queryLanguageAvailability(language: TtsLanguage): TtsAvailability {
    val engine = tts ?: return TtsAvailability.UNAVAILABLE
    val locale = Locale.forLanguageTag(language.localeTag)
    val result = runCatching { engine.isLanguageAvailable(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
    return when {
      result >= TextToSpeech.LANG_AVAILABLE -> TtsAvailability.AVAILABLE
      result == TextToSpeech.LANG_MISSING_DATA -> TtsAvailability.MISSING_DATA
      else -> TtsAvailability.MISSING_DATA
    }
  }

  private fun buildAudioAttributes(channel: AudioChannel): AudioAttributes {
    val usage =
      when (channel) {
        AudioChannel.MEDIA -> AudioAttributes.USAGE_MEDIA
        AudioChannel.NOTIFICATION -> AudioAttributes.USAGE_NOTIFICATION
      }
    return AudioAttributes.Builder()
      .setUsage(usage)
      .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
      .build()
  }

  private fun requestTransientDuckFocus(attrs: AudioAttributes) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val request =
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
          .setAudioAttributes(attrs)
          .setAcceptsDelayedFocusGain(false)
          .setOnAudioFocusChangeListener {}
          .build()
      activeFocusRequest = request
      audioManager.requestAudioFocus(request)
    } else {
      @Suppress("DEPRECATION")
      audioManager.requestAudioFocus(
        null,
        AudioManager.STREAM_MUSIC,
        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
      )
    }
  }

  private fun abandonFocus() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      activeFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
      activeFocusRequest = null
    }
  }

  private fun acquirePlaybackWakeLock() {
    runCatching { playbackWakeLock.acquire(PLAYBACK_WAKE_LOCK_TIMEOUT_MS) }
  }

  private fun releasePlaybackWakeLock() {
    runCatching { if (playbackWakeLock.isHeld) playbackWakeLock.release() }
  }

  fun stopCurrentPlayback() {
    playbackGeneration++
    synchronized(lock) {
      mediaPlayer?.let { releasePlayer(it) }
      mediaPlayer = null
    }
    if (ttsReady) {
      runCatching { tts?.stop() }
    }
    abandonFocus()
    releasePlaybackWakeLock()
    _activeVoicePlayback.value = null
  }

  private fun releasePlayer(mp: MediaPlayer) {
    runCatching {
      if (mp.isPlaying) mp.stop()
      mp.reset()
      mp.release()
    }
    synchronized(lock) {
      if (mediaPlayer === mp) mediaPlayer = null
    }
  }

  companion object {
    private const val PLAYBACK_WAKE_LOCK_TIMEOUT_MS = 30_000L
  }
}
