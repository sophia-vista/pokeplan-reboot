package app.pokeplan

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

abstract class OpenAppTile(private val label: String, private val icon: Int, private val place: String, private val addTask: Boolean) : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = this@OpenAppTile.label
            icon = Icon.createWithResource(this@OpenAppTile, this@OpenAppTile.icon)
            updateTile()
        }
    }

    override fun onClick() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_TAB, place)
            .putExtra(MainActivity.EXTRA_ADD_TASK, addTask)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, place.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

class AddTaskTile : OpenAppTile("Add task", R.drawable.ic_tile_check, "PLANNER", addTask = true)

class FocusTile : OpenAppTile("Focus", R.drawable.ic_tile_timer, "FOCUS", addTask = false)

/** The quick-settings tile for PokéLife Camera (GEAR 5.24A.4). A locked phone is unlocked first; the lock screen's own camera shortcut opens the secure camera instead. */
class CameraTile : TileService() {
    override fun onStartListening() {
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = getString(R.string.camera_tile)
            icon = Icon.createWithResource(this@CameraTile, R.drawable.ic_tile_camera)
            updateTile()
        }
    }

    override fun onClick() {
        val open = {
            val intent = Intent(this, CameraActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT >= 34) {
                startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
        if (isLocked) unlockAndRun(open) else open()
    }
}
