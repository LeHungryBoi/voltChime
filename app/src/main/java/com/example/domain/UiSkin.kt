package com.example.domain

/**
 * Optional interface skins. [TACTILE] is the default brushed-aluminum/anodized-graphite UI.
 * [BENCH_CONSOLE] is the optional VC-800 Bench Console skin (anodized gunmetal chassis, amber
 * VFD readout, analog VU meter, mechanical keybank, synthesized hardware UI sounds).
 */
enum class UiSkin(val storageKey: String) {
  TACTILE("tactile"),
  BENCH_CONSOLE("bench_console");

  companion object {
    fun fromKey(key: String?): UiSkin = entries.firstOrNull { it.storageKey == key } ?: TACTILE
  }
}
