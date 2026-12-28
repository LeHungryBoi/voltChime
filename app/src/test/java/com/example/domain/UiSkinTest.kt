package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class UiSkinTest {

  @Test
  fun defaultsToTactileForMissingOrUnknownKeys() {
    assertEquals(UiSkin.TACTILE, UiSkin.fromKey(null))
    assertEquals(UiSkin.TACTILE, UiSkin.fromKey(""))
    assertEquals(UiSkin.TACTILE, UiSkin.fromKey("unknown"))
  }

  @Test
  fun parsesStoredKeys() {
    assertEquals(UiSkin.TACTILE, UiSkin.fromKey("tactile"))
    assertEquals(UiSkin.BENCH_CONSOLE, UiSkin.fromKey("bench_console"))
  }

  @Test
  fun storageKeysRoundTripForEveryEntry() {
    UiSkin.entries.forEach { skin ->
      assertEquals(skin, UiSkin.fromKey(skin.storageKey))
    }
  }

  @Test
  fun appSettingsDefaultsToTactileSkin() {
    assertEquals(UiSkin.TACTILE, AppSettings().uiSkin)
  }
}
