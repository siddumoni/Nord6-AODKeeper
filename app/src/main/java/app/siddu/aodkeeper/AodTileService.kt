package app.siddu.aodkeeper

import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast

/** Quick Settings tile: pull down the shade, tap "AOD fix" after a reboot. */
class AodTileService : TileService() {

    override fun onStartListening() {
        qsTile?.let {
            it.label = "AOD fix"
            it.state = Tile.STATE_INACTIVE
            it.updateTile()
        }
    }

    override fun onClick() {
        qsTile?.let {
            it.state = Tile.STATE_ACTIVE
            it.updateTile()
        }
        val app = applicationContext
        Thread {
            var last = ""
            val ok = AodRunner.fire(app, null) { last = it }
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(app, if (ok) "AOD kept on" else last, Toast.LENGTH_LONG).show()
                qsTile?.let {
                    it.state = if (ok) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                    it.updateTile()
                }
            }
        }.start()
    }
}
