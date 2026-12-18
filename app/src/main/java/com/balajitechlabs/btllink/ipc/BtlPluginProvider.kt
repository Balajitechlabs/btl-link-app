package com.balajitechlabs.btllink.ipc

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import com.balajitechlabs.btllink.data.UrlShortener
import kotlinx.coroutines.runBlocking

class BtlPluginProvider : ContentProvider() {

    companion object {
        private val ALLOWED_HOSTS = setOf(
            BtlPluginContract.PLUGIN_PACKAGE,
            "com.sameerasw.essentials",
            "com.sameerasw.essentials.btllink",
        )
    }

    override fun onCreate(): Boolean = true

    private fun enforceCallerAllowed() {
        val caller = callingPackage
        if (caller == null || caller !in ALLOWED_HOSTS) {
            throw SecurityException("Caller '$caller' is not an authorized BTL-link host")
        }
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        enforceCallerAllowed()
        val ctx = context ?: return Bundle().apply { putBoolean(BtlPluginContract.EXTRA_OK, false) }

        return when (method) {
            BtlPluginContract.METHOD_GET_STATE -> buildStateBundle(ctx)

            BtlPluginContract.METHOD_SET_SETTING -> {
                val key = extras?.getString(BtlPluginContract.EXTRA_SETTING_KEY).orEmpty()
                when (key) {
                    BtlPluginContract.SETTING_DEFAULT_EXPIRATION -> {
                        val expKey = extras?.getString(BtlPluginContract.EXTRA_SETTING_STRING)
                        val exp = UrlShortener.Expiration.entries.find { it.key == expKey }
                        if (exp != null) UrlShortener.setDefaultExpiration(ctx, exp)
                    }
                    BtlPluginContract.SETTING_AUTO_STRIP_TRACKING -> {
                        UrlShortener.setAutoStripTrackingEnabled(
                            ctx,
                            extras?.getBoolean(BtlPluginContract.EXTRA_SETTING_BOOL, true) ?: true,
                        )
                    }
                    BtlPluginContract.SETTING_AUTO_COPY -> {
                        UrlShortener.setAutoCopyEnabled(
                            ctx,
                            extras?.getBoolean(BtlPluginContract.EXTRA_SETTING_BOOL, true) ?: true,
                        )
                    }
                    BtlPluginContract.SETTING_NOTIFICATIONS_ENABLED -> {
                        UrlShortener.setNotificationEnabled(
                            ctx,
                            extras?.getBoolean(BtlPluginContract.EXTRA_SETTING_BOOL, true) ?: true,
                        )
                    }
                    BtlPluginContract.SETTING_SHOW_IN_SHARE_SHEET -> {
                        UrlShortener.setShowInShareSheetEnabled(
                            ctx,
                            extras?.getBoolean(BtlPluginContract.EXTRA_SETTING_BOOL, true) ?: true,
                        )
                    }
                    BtlPluginContract.SETTING_SHOW_HISTORY_IN_SHARE_SHEET -> {
                        UrlShortener.setShowHistoryInShareSheetEnabled(
                            ctx,
                            extras?.getBoolean(BtlPluginContract.EXTRA_SETTING_BOOL, true) ?: true,
                        )
                    }
                    BtlPluginContract.SETTING_SHARE_SHEET_SIMPLE_MODE -> {
                        UrlShortener.setShareSheetSimpleModeEnabled(
                            ctx,
                            extras?.getBoolean(BtlPluginContract.EXTRA_SETTING_BOOL, true) ?: true,
                        )
                    }
                }
                buildStateBundle(ctx)
            }

            BtlPluginContract.METHOD_SHORTEN -> {
                val url = extras?.getString(BtlPluginContract.EXTRA_URL).orEmpty()
                val expKey = extras?.getString(BtlPluginContract.EXTRA_EXPIRATION)
                val expiration = UrlShortener.Expiration.entries.find { it.key == expKey }
                    ?: UrlShortener.getDefaultExpiration(ctx)
                val alias = extras?.getString(BtlPluginContract.EXTRA_ALIAS)
                val passcode = extras?.getString(BtlPluginContract.EXTRA_PASSCODE)
                val stripTracking = if (extras?.containsKey(BtlPluginContract.EXTRA_STRIP_TRACKING) == true) {
                    extras.getBoolean(BtlPluginContract.EXTRA_STRIP_TRACKING)
                } else {
                    null
                }
                runBlocking {
                    try {
                        val shortUrl = UrlShortener.shortenUrl(
                            url = url,
                            expiration = expiration,
                            customSlug = alias,
                            passcode = passcode,
                            stripTrackingOverride = stripTracking,
                            context = ctx,
                            clientAppHeader = "Essentials",
                        )
                        buildStateBundle(ctx).apply {
                            putString(BtlPluginContract.EXTRA_SHORT_URL, shortUrl)
                        }
                    } catch (e: Exception) {
                        encodeErrorBundle(e)
                    }
                }
            }

            BtlPluginContract.METHOD_CHECK_ALIAS -> {
                val alias = extras?.getString(BtlPluginContract.EXTRA_ALIAS).orEmpty()
                val status = runBlocking { UrlShortener.checkAliasAvailability(alias, context = ctx) }
                Bundle().apply {
                    putBoolean(BtlPluginContract.EXTRA_OK, true)
                    putString(BtlPluginContract.EXTRA_ALIAS_STATUS, status.name)
                }
            }

            BtlPluginContract.METHOD_REFRESH_STATUSES -> {
                val changed = runBlocking { UrlShortener.refreshHistoryStatuses(ctx) }
                buildStateBundle(ctx).apply {
                    putBoolean("changed", changed)
                }
            }

            BtlPluginContract.METHOD_DELETE_LINK -> {
                val itemId = extras?.getString(BtlPluginContract.EXTRA_ITEM_ID).orEmpty()
                val ok = if (itemId.isNotBlank()) {
                    runBlocking { UrlShortener.deleteShortLinkById(ctx, itemId) }
                } else {
                    true
                }
                buildStateBundle(ctx).apply {
                    putBoolean(BtlPluginContract.EXTRA_OK, ok)
                }
            }

            BtlPluginContract.METHOD_CLEAR_ALL -> {
                val ok = runBlocking { UrlShortener.clearHistoryAndDatabase(ctx) }
                buildStateBundle(ctx).apply {
                    putBoolean(BtlPluginContract.EXTRA_OK, ok)
                }
            }

            else -> Bundle().apply { putBoolean(BtlPluginContract.EXTRA_OK, false) }
        }
    }

    private fun buildStateBundle(ctx: android.content.Context): Bundle = Bundle().apply {
        putBoolean(BtlPluginContract.EXTRA_OK, true)
        putString(BtlPluginContract.EXTRA_HISTORY_JSON, UrlShortener.getHistoryJson(ctx))
        putString(BtlPluginContract.SETTING_DEFAULT_EXPIRATION, UrlShortener.getDefaultExpiration(ctx).key)
        putBoolean(BtlPluginContract.SETTING_AUTO_STRIP_TRACKING, UrlShortener.isAutoStripTrackingEnabled(ctx))
        putBoolean(BtlPluginContract.SETTING_AUTO_COPY, UrlShortener.isAutoCopyEnabled(ctx))
        putBoolean(BtlPluginContract.SETTING_NOTIFICATIONS_ENABLED, UrlShortener.isNotificationEnabled(ctx))
        putBoolean(BtlPluginContract.SETTING_SHOW_IN_SHARE_SHEET, UrlShortener.isShowInShareSheetEnabled(ctx))
        putBoolean(BtlPluginContract.SETTING_SHOW_HISTORY_IN_SHARE_SHEET, UrlShortener.isShowHistoryInShareSheetEnabled(ctx))
        putBoolean(BtlPluginContract.SETTING_SHARE_SHEET_SIMPLE_MODE, UrlShortener.isShareSheetSimpleModeEnabled(ctx))
    }

    private fun encodeErrorBundle(e: Exception): Bundle = Bundle().apply {
        putBoolean(BtlPluginContract.EXTRA_OK, false)
        putString(BtlPluginContract.EXTRA_ERROR_MESSAGE, e.message.orEmpty())
        val type = when (e) {
            is UrlShortener.ShortenException.LockdownException -> "lockdown"
            is UrlShortener.ShortenException.ReservedAliasException -> {
                putString(BtlPluginContract.EXTRA_ERROR_SLUG, e.slug)
                "reserved_alias"
            }
            is UrlShortener.ShortenException.SlugConflictException -> {
                putString(BtlPluginContract.EXTRA_ERROR_SLUG, e.slug)
                "slug_conflict"
            }
            is UrlShortener.ShortenException.InvalidUrlException -> "invalid_url"
            is UrlShortener.ShortenException.InvalidAliasException -> "invalid_alias"
            is UrlShortener.ShortenException.RateLimitException -> "rate_limit"
            is UrlShortener.ShortenException.PayloadTooLargeException -> "payload_too_large"
            is UrlShortener.ShortenException.NetworkException -> {
                putBoolean(BtlPluginContract.EXTRA_ERROR_OFFLINE, e.isOffline)
                "network"
            }
            else -> "generic"
        }
        putString(BtlPluginContract.EXTRA_ERROR_TYPE, type)
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
