package in.zusuki.rider.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import in.zusuki.rider.ble.ClusterLink

/**
 * Quick Settings tile: one tap to start or stop the dash link from the
 * notification shade, without opening the app.
 */
class DashTileService : TileService() {

    override fun onStartListening() { refresh() }

    override fun onClick() {
        val running = DashService.instance != null
        if (running) DashService.stop(this) else DashService.start(this)
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val connected = DashService.linkState == ClusterLink.State.READY
        val running = DashService.instance != null
        tile.state = if (connected) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = when {
            connected -> "Dash Connected"
            running -> "Searching…"
            else -> "Connect Dash"
        }
        tile.subtitle = when {
            connected -> "Tap to disconnect"
            running -> "Tap to stop"
            else -> "Tap to connect"
        }
        tile.updateTile()
    }
}
