package com.example.ui.bench

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

/**
 * Plays synthesized VC-800 hardware UI sounds through AudioTrack. Each clip is rendered once
 * on a background daemon thread and released after its short duration; failures are swallowed
 * so a device with restricted audio can never crash the UI.
 *
 * Voice-pack on/off uses the V2 Field Annunciator cam-latch clunk, while expand/collapse keeps
 * the shared relay latch — the exact sound combination requested for the optional skin.
 */
class BenchSoundPlayer {
  private val executor =
    Executors.newSingleThreadExecutor { runnable ->
      Thread(runnable, "bench-ui-sound").apply { isDaemon = true }
    }
  private val mainHandler = Handler(Looper.getMainLooper())
  private val clips = HashMap<String, ShortArray>()

  fun keyClick() = play("key_click") { BenchSoundSynth.keyClick() }

  fun switchClack(isOn: Boolean) = play(if (isOn) "switch_on" else "switch_off") {
    BenchSoundSynth.switchClack(isOn)
  }

  fun latch() = play("latch") { BenchSoundSynth.latch() }

  fun detent() = play("detent") { BenchSoundSynth.detent() }

  fun camClunk(closing: Boolean) = play(if (closing) "cam_close" else "cam_open") {
    BenchSoundSynth.camClunk(closing)
  }

  fun release() {
    runCatching { executor.shutdownNow() }
    clips.clear()
  }

  private fun play(key: String, render: () -> ShortArray) {
    try {
      val pcm = clips.getOrPut(key, render)
      executor.execute { playNow(pcm) }
    } catch (_: Throwable) {
      // UI sounds are best-effort.
    }
  }

  private fun playNow(pcm: ShortArray) {
    var track: AudioTrack? = null
    try {
      val bytes = pcm.size * 2
      track =
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(BenchSoundSynth.SAMPLE_RATE)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(bytes)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
      track.write(pcm, 0, pcm.size)
      track.play()
      val active = track
      val durationMs = pcm.size * 1000L / BenchSoundSynth.SAMPLE_RATE + 220L
      mainHandler.postDelayed({
        runCatching { active.stop() }
        runCatching { active.release() }
      }, durationMs)
    } catch (_: Throwable) {
      runCatching { track?.release() }
    }
  }
}
