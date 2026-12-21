package com.balajitechlabs.btllink.tile

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import com.balajitechlabs.btllink.R
import com.balajitechlabs.btllink.ShareShortenActivity

class ShortenerTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = getString(R.string.tile_url_shortener)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = getString(R.string.tile_url_shortener_subtitle)
            }
            icon = Icon.createWithResource(this@ShortenerTileService, R.drawable.rounded_link_24)
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        // On Android 10+, background TileServices cannot read the clipboard.
        // Launch ShareShortenActivity so a focused window reads the clipboard reliably.
        val launchIntent = Intent(this, ShareShortenActivity::class.java).apply {
            putExtra(ShareShortenActivity.EXTRA_FROM_CLIPBOARD, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val wrapper = PendingIntentActivityWrapper(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT,
            false,
        )
        TileServiceCompat.startActivityAndCollapse(this, wrapper)
    }
}
