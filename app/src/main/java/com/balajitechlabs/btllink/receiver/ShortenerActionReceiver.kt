package com.balajitechlabs.btllink.receiver

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.balajitechlabs.btllink.R
import com.balajitechlabs.btllink.data.UrlShortener

class ShortenerActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_COPY = "com.balajitechlabs.btllink.action.COPY_SHORT_URL"
        const val ACTION_SHARE = "com.balajitechlabs.btllink.action.SHARE_SHORT_URL"
        const val EXTRA_URL = "extra_short_url"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val shortUrl = intent.getStringExtra(EXTRA_URL) ?: return
        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, UrlShortener.NOTIFICATION_ID)

        when (intent.action) {
            ACTION_COPY -> {
                try {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Shortened Link", shortUrl))
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(context, context.getString(R.string.action_copy_clipboard), Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Log.w("BtlReceiver", "Failed to copy URL", e)
                }
                dismissNotification(context, notifId)
            }

            ACTION_SHARE -> {
                try {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_TEXT, shortUrl)
                        type = "text/plain"
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    val chooser = Intent.createChooser(sendIntent, null).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                } catch (e: Exception) {
                    Log.w("BtlReceiver", "Failed to launch share sheet", e)
                }
                dismissNotification(context, notifId)
            }
        }
    }

    private fun dismissNotification(context: Context, notifId: Int) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notifId)
        } catch (_: Exception) {
        }
    }
}
