package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoicePackTakesTest {

  private val pack =
    VoicePack(
      id = "takes_demo",
      name = "Takes Demo",
      author = "test",
      version = "1.0",
      language = "ja",
      description = "",
      clips = emptyMap(),
      sizeBytes = 0L,
      importedAtEpochMs = 0L,
      takes =
        listOf(
          VoicePackTake(id = "t1", label = "First"),
          VoicePackTake(id = "t2", label = "Second"),
          VoicePackTake(id = "t3", label = "Third"),
        ),
      takeClips =
        mapOf(
          "10" to
            listOf(
              VoicePackTakeClip("t1", "t1/10.mp3"),
              VoicePackTakeClip("t2", "t2/10.mp3"),
              VoicePackTakeClip("t3", "t3/10.mp3"),
            ),
          "10_charging" to listOf(VoicePackTakeClip("t2", "t2/10_charging.mp3")),
          "20" to listOf(VoicePackTakeClip("t1", "t1/20.mp3")),
        ),
    )

  @Test
  fun isMultiTakeAndCoverageCountTakeClips() {
    assertTrue(pack.isMultiTake)
    assertEquals(2, pack.standardCoverageCount)
    assertTrue(pack.hasStandardClip(10))
    assertTrue(pack.hasStandardClip(20))
    assertFalse(pack.hasStandardClip(30))
  }

  @Test
  fun enabledTakeClipsKeepDeclaredOrderAndSkipDisabled() {
    val all = pack.resolveEnabledTakeClips(level = 10, isCharging = false, disabledTakeIds = emptySet())
    assertEquals(listOf("t1/10.mp3", "t2/10.mp3", "t3/10.mp3"), all.map { it.path })

    val withoutSecond =
      pack.resolveEnabledTakeClips(level = 10, isCharging = false, disabledTakeIds = setOf("t2"))
    assertEquals(listOf("t1", "t3"), withoutSecond.map { it.takeId })
  }

  @Test
  fun chargingPrefersTakeChargingClipThenFallsBackToDischarge() {
    val charging =
      pack.resolveEnabledTakeClips(level = 10, isCharging = true, disabledTakeIds = emptySet())
    assertEquals(
      listOf("t1/10.mp3", "t2/10_charging.mp3", "t3/10.mp3"),
      charging.map { it.path },
    )
  }

  @Test
  fun disabledTakesYieldNoCandidatesForTtsFallback() {
    val none =
      pack.resolveEnabledTakeClips(
        level = 10,
        isCharging = false,
        disabledTakeIds = setOf("t1", "t2", "t3"),
      )
    assertTrue(none.isEmpty())

    val noClipLevel =
      pack.resolveEnabledTakeClips(level = 30, isCharging = false, disabledTakeIds = emptySet())
    assertTrue(noClipLevel.isEmpty())
  }

  @Test
  fun resolveTakeClipPathIgnoresToggleState() {
    assertEquals("t2/10.mp3", pack.resolveTakeClipPath(10, isCharging = false, takeId = "t2"))
    assertEquals("t2/10_charging.mp3", pack.resolveTakeClipPath(10, isCharging = true, takeId = "t2"))
    assertEquals("t1/20.mp3", pack.resolveTakeClipPath(20, isCharging = true, takeId = "t1"))
    assertNull(pack.resolveTakeClipPath(30, isCharging = false, takeId = "t1"))
    assertNull(pack.resolveTakeClipPath(20, isCharging = false, takeId = "t2"))
  }

  @Test
  fun hasEnabledClipReflectsDisabledTakesAndMissingClips() {
    assertTrue(pack.hasEnabledClip(10, emptySet()))
    assertTrue(pack.hasEnabledClip(10, setOf("t1", "t2")))
    assertFalse(pack.hasEnabledClip(10, setOf("t1", "t2", "t3")))
    assertFalse(pack.hasEnabledClip(30, emptySet()))
  }

  @Test
  fun takeLabelLooksUpDeclaredLabel() {
    assertEquals("Second", pack.takeLabel("t2"))
    assertNull(pack.takeLabel("missing"))
  }
}
