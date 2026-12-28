package com.example.ui.bench

import java.util.Random
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Pure PCM synthesizer for the VC-800 Bench Console UI sound set. Mirrors the Web Audio
 * synthesis in demo/v1-bench-console/js/audio.js (plus the AN/VC-7 cam-latch clunk used for
 * voice-pack on/off in the optional skin). Clips are rendered offline as 16-bit mono PCM so
 * the skin needs no bundled audio assets. Deterministic seeds keep unit tests stable.
 */
object BenchSoundSynth {
  const val SAMPLE_RATE = 44100

  private enum class Wave { SINE, TRIANGLE, SQUARE }

  /** PBT mechanical key bottom-out click. */
  fun keyClick(): ShortArray = render(0.07f) { buf, sr ->
    noiseBurst(buf, sr, startSec = 0f, durSec = 0.022f, freq = 2400f, q = 1.4f, peak = 0.16f, seed = 11)
    tone(buf, sr, startSec = 0f, freq = 165f, durSec = 0.035f, peak = 0.11f, wave = Wave.TRIANGLE)
  }

  /** Heavy metal bat toggle clack. */
  fun switchClack(isOn: Boolean): ShortArray = render(0.08f) { buf, sr ->
    noiseBurst(
      buf,
      sr,
      startSec = 0f,
      durSec = 0.03f,
      freq = if (isOn) 1750f else 1250f,
      q = 1.8f,
      peak = 0.24f,
      seed = if (isOn) 21 else 22,
    )
    tone(
      buf,
      sr,
      startSec = 0f,
      freq = if (isOn) 230f else 165f,
      durSec = 0.045f,
      peak = 0.14f,
      wave = Wave.SQUARE,
    )
  }

  /** Interlocking piano-key relay latch (voice-pack expand/collapse). */
  fun latch(): ShortArray = render(0.09f) { buf, sr ->
    noiseBurst(buf, sr, startSec = 0f, durSec = 0.028f, freq = 900f, q = 1.2f, peak = 0.22f, seed = 31)
    noiseBurst(buf, sr, startSec = 0.028f, durSec = 0.018f, freq = 2100f, q = 2.2f, peak = 0.15f, seed = 32)
    tone(buf, sr, startSec = 0f, freq = 120f, durSec = 0.05f, peak = 0.13f, wave = Wave.TRIANGLE)
  }

  /** Rotary selector detent tick. */
  fun detent(): ShortArray = render(0.05f) { buf, sr ->
    noiseBurst(buf, sr, startSec = 0f, durSec = 0.012f, freq = 3600f, q = 3.0f, peak = 0.16f, seed = 41)
    tone(buf, sr, startSec = 0f, freq = 2900f, durSec = 0.018f, peak = 0.06f, wave = Wave.SINE)
  }

  /**
   * Heavy cam-latch metal clunk for plug-in radio modules (taken from V2 Field Annunciator
   * for voice-pack on/off in the optional Bench Console skin).
   */
  fun camClunk(closing: Boolean): ShortArray = render(0.12f) { buf, sr ->
    noiseBurst(
      buf,
      sr,
      startSec = 0f,
      durSec = 0.04f,
      freq = if (closing) 680f else 950f,
      q = 1.1f,
      peak = 0.28f,
      seed = if (closing) 51 else 52,
    )
    tone(
      buf,
      sr,
      startSec = 0f,
      freq = if (closing) 95f else 135f,
      durSec = 0.08f,
      peak = 0.2f,
      wave = Wave.SINE,
    )
    noiseBurst(buf, sr, startSec = 0.045f, durSec = 0.02f, freq = 2200f, q = 2.0f, peak = 0.14f, seed = 53)
  }

  private fun render(durationSec: Float, block: (FloatArray, Int) -> Unit): ShortArray {
    val sr = SAMPLE_RATE
    val buffer = FloatArray((sr * durationSec).toInt().coerceAtLeast(1))
    block(buffer, sr)
    val pcm = ShortArray(buffer.size)
    for (i in buffer.indices) {
      val clipped = buffer[i].coerceIn(-1f, 1f)
      pcm[i] = (clipped * Short.MAX_VALUE).toInt().toShort()
    }
    return pcm
  }

  private fun noiseBurst(
    buf: FloatArray,
    sr: Int,
    startSec: Float,
    durSec: Float,
    freq: Float,
    q: Float,
    peak: Float,
    seed: Int,
  ) {
    val start = (startSec * sr).toInt()
    val len = (durSec * sr).toInt().coerceAtLeast(1)
    if (start >= buf.size) return
    val random = Random(seed.toLong())
    // RBJ band-pass biquad (constant peak gain) matching Web Audio's bandpass filter.
    val w0 = 2.0 * PI * freq / sr
    val alpha = sin(w0) / (2.0 * q)
    val a0 = 1.0 + alpha
    val b0 = alpha / a0
    val b2 = -alpha / a0
    val a1 = -2.0 * cos(w0) / a0
    val a2 = (1.0 - alpha) / a0
    var x1 = 0.0
    var x2 = 0.0
    var y1 = 0.0
    var y2 = 0.0
    val ratio = 0.0008f / peak
    for (i in 0 until len) {
      val idx = start + i
      if (idx >= buf.size) break
      val x0 = random.nextDouble() * 2.0 - 1.0
      val y0 = b0 * x0 + b2 * x2 - a1 * y1 - a2 * y2
      x2 = x1
      x1 = x0
      y2 = y1
      y1 = y0
      val t = i.toFloat() / sr
      val env = peak * ratio.pow(t / durSec)
      buf[idx] += (y0 * env).toFloat()
    }
  }

  private fun tone(
    buf: FloatArray,
    sr: Int,
    startSec: Float,
    freq: Float,
    durSec: Float,
    peak: Float,
    wave: Wave,
  ) {
    val start = (startSec * sr).toInt()
    val len = (durSec * sr).toInt().coerceAtLeast(1)
    val attackLen = (0.004f * sr).toInt().coerceAtLeast(1)
    val decaySpan = (durSec - 0.004f).coerceAtLeast(0.001f)
    val ratio = 0.0001 / peak
    for (i in 0 until len) {
      val idx = start + i
      if (idx >= buf.size) break
      val phase = 2.0 * PI * freq * i / sr
      val sample =
        when (wave) {
          Wave.SINE -> sin(phase)
          Wave.TRIANGLE -> 2.0 / PI * asin(sin(phase))
          Wave.SQUARE -> if (sin(phase) >= 0.0) 1.0 else -1.0
        }
      val env =
        if (i < attackLen) {
          peak * (i.toFloat() / attackLen)
        } else {
          val t = (i - attackLen).toFloat() / sr
          peak * exp(kotlin.math.ln(ratio).toFloat() * (t / decaySpan))
        }
      buf[idx] += (sample * env).toFloat()
    }
  }
}
