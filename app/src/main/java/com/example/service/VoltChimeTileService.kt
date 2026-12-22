package com.example.service

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.example.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Quick Settings tile that pauses/resumes automatic VoltChime announcements.
 * ACTIVE tile state means paused. Reads the synchronously mirrored pause flag so the
 * shade updates immediately, then persists through SettingsRepository (DataStore).
 */
class VoltChimeTileService : TileService() {

  override fun onStartListening() {
    super.onStartListening()
    renderTile(SettingsRepository.readCachedPaused(this))
  }

  override fun onClick() {
    super.onClick()
    val nextPaused = !SettingsRepository.readCachedPaused(this)
    SettingsRepository.writeCachedPaused(this, nextPaused)
    renderTile(nextPaused)
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      SettingsRepository(applicationContext).setPaused(nextPaused)
    }
  }

  private fun renderTile(paused: Boolean) {
    val tile = qsTile ?: return
    tile.state = if (paused) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
    tile.label = getString(R.string.tile_label)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      tile.subtitle =
        getString(if (paused) R.string.tile_subtitle_paused else R.string.tile_subtitle_active)
    }
    tile.icon = Icon.createWithResource(this, R.drawable.ic_stat_voltchime)
    tile.updateTile()
  }

  companion object {
    fun requestTileRefresh(context: Context) {
      runCatching {
        TileService.requestListeningState(
          context.applicationContext,
          ComponentName(context.applicationContext, VoltChimeTileService::class.java),
        )
      }
    }
  }
}
