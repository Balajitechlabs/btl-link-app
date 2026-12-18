package com.balajitechlabs.btllink.tile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.balajitechlabs.btllink.R
import com.balajitechlabs.btllink.data.UrlShortener
import com.balajitechlabs.btllink.util.HapticUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ShortenerTileService : TileService() {

    private var tileScope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = getString(R.string.tile_url_shortener)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                subtitle = getString(R.string.tile_url_shortener_subtitle)
            }
            icon = Icon.createWithResource(this@ShortenerTileService, R.drawable.rounded_link_24)
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = clipboard.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
        val target = UrlShortener.extractFirstUrl(text)
        if (target == null) {
            Toast.makeText(this, getString(R.string.shorten_qs_no_url_clipboard), Toast.LENGTH_SHORT).show()
            return
        }

        val scope = tileScope ?: CoroutineScope(SupervisorJob() + Dispatchers.Main).also { tileScope = it }
        scope.launch(Dispatchers.IO) {
            try {
                val shortUrl = UrlShortener.shortenUrl(
                    url = target,
                    expiration = UrlShortener.getDefaultExpiration(this@ShortenerTileService),
                    context = this@ShortenerTileService,
                    autoCopyOnSuccess = true,
                )
                withContext(Dispatchers.Main) {
                    try {
                        clipboard.setPrimaryClip(ClipData.newPlainText("Shortened Link", shortUrl))
                    } catch (_: Exception) {
                    }
                    HapticUtil.performServiceConfirmHaptic(this@ShortenerTileService)
                    Toast.makeText(
                        this@ShortenerTileService,
                        getString(R.string.shorten_qs_success, shortUrl),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@ShortenerTileService,
                        getString(UrlShortener.mapErrorStringRes(e)),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
    }

    override fun onDestroy() {
        tileScope?.cancel()
        tileScope = null
        super.onDestroy()
    }
}
