package com.umain.io2026.platform

import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.umain.io2026.MainActivity

/**
 * Quick Settings tile that opens the Mobile Code tab.
 *
 * Users add the tile through the system Quick Settings editor; tapping it
 * launches [MainActivity] with [MobileCodeShortcut.EXTRA_DEEP_LINK] set so
 * the activity can route directly into the QR screen. The tile flashes
 * `STATE_ACTIVE` momentarily as visual feedback, then resets to inactive on
 * the next listening pass.
 */
class MobileCodeTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = "Mobile Code"
            contentDescription = "Open the Umain mobile code"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            updateTile()
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MobileCodeShortcut.EXTRA_DEEP_LINK, MobileCodeShortcut.ID)
        }
        startActivityAndCollapse(
            android.app.PendingIntent.getActivity(
                this,
                0,
                intent,
                android.app.PendingIntent.FLAG_IMMUTABLE or
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
    }
}
