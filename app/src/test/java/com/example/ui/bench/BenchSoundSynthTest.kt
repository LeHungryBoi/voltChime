package com.example.ui.bench

import kotlin.math.abs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BenchSoundSynthTest {

  private val clips: Map<String, ShortArray> =
    mapOf(
      "keyClick" to BenchSoundSynth.keyClick(),
      "switchOn" to BenchSoundSynth.switchClack(true),
      "switchOff" to BenchSoundSynth.switchClack(false),
      "latch" to BenchSoundSynth.latch(),
      "detent" to BenchSoundSynth.detent(),
      "camClose" to BenchSoundSynth.camClunk(true),
      "camOpen" to BenchSoundSynth.camClunk(false),
    )

  @Test
  fun everyClipHasExpectedLengthAndAudibleEnergy() {
    clips.forEach { (name, pcm) ->
      assertTrue("$name should not be empty", pcm.isNotEmpty())
      val peak = pcm.maxOf { abs(it.toInt()) }
      assertTrue("$name should be audible (peak=$peak)", peak >= 800)
      assertTrue("$name should stay well below clipping (peak=$peak)", peak <= 30000)
    }
  }

  @Test
  fun clipsDecayTowardSilenceAtTheTail() {
    clips.forEach { (name, pcm) ->
      val peak = pcm.maxOf { abs(it.toInt()) }.coerceAtLeast(1)
      val tailPeak = pcm.takeLast(64).maxOf { abs(it.toInt()) }
      assertTrue("$name tail should decay (tail=$tailPeak peak=$peak)", tailPeak < peak * 0.35)
    }
  }

  @Test
  fun synthesisIsDeterministic() {
    assertArrayEquals(BenchSoundSynth.keyClick(), BenchSoundSynth.keyClick())
    assertArrayEquals(BenchSoundSynth.latch(), BenchSoundSynth.latch())
    assertArrayEquals(BenchSoundSynth.detent(), BenchSoundSynth.detent())
    assertArrayEquals(BenchSoundSynth.camClunk(true), BenchSoundSynth.camClunk(true))
  }

  @Test
  fun onAndOffVariantsUseDistinctWaveforms() {
    assertFalse(clips.getValue("switchOn").contentEquals(clips.getValue("switchOff")))
    assertFalse(clips.getValue("camClose").contentEquals(clips.getValue("camOpen")))
  }

  @Test
  fun camClunkIsLongerThanKeyClick() {
    assertTrue(clips.getValue("camClose").size > clips.getValue("keyClick").size)
    assertTrue(clips.getValue("latch").size > clips.getValue("detent").size)
  }
}
