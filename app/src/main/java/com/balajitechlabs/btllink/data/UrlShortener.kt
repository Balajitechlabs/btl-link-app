package com.balajitechlabs.btllink.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import com.balajitechlabs.btllink.R
import com.balajitechlabs.btllink.receiver.ShortenerActionReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

object UrlShortener {

    private const val TAG = "BtlShortener"
    private const val PREFS_NAME = "btl_link_prefs"
    private const val PREF_KEY_HISTORY = "url_shortener_history"
    private const val PREF_KEY_CUSTOM_DOMAIN = "url_shortener_custom_domain"
    private const val PREF_KEY_DEFAULT_EXPIRATION = "url_shortener_default_expiration"
    private const val PREF_KEY_AUTO_STRIP_TRACKING = "url_shortener_auto_strip_tracking"
    private const val PREF_KEY_AUTO_COPY = "url_shortener_auto_copy"
    private const val PREF_KEY_NOTIFICATIONS_ENABLED = "url_shortener_notifications_enabled"
    private const val PREF_KEY_SHARE_SHEET_HISTORY = "url_shortener_share_sheet_history"
    private const val PREF_KEY_SHARE_SHEET_SIMPLE = "url_shortener_share_sheet_simple"
    private const val PREF_KEY_SHARE_SHEET_AUTO_CLOSE = "url_shortener_share_sheet_auto_close"
    private const val PREF_KEY_ANONYMOUS_TP_STATS = "url_shortener_anonymous_tp_stats"
    private const val PREF_KEY_TP_HOURLY_TIMESTAMPS = "url_shortener_tp_hourly_timestamps"
    private const val TP_HOUR_WINDOW_MS = 3_600_000L
    const val THIRD_PARTY_HOURLY_LIMIT = 200
    private const val PREF_KEY_LAST_ESSENTIALS_INTENT_AT = "last_essentials_intent_at"
    private const val PREF_KEY_LAST_ESSENTIALS_INTENT_IS_TEST = "last_essentials_intent_is_test"
    private const val PREF_KEY_THEME_MODE = "app_theme_mode"
    private const val PREF_KEY_DYNAMIC_COLOR = "app_dynamic_color"
    private const val PREF_KEY_PITCH_BLACK = "app_pitch_black"
    private const val PREF_KEY_MONOCHROME = "app_monochrome"
    private const val PREF_KEY_ONBOARDING_DONE = "app_onboarding_done"
    private const val PREF_KEY_PENDING_HIGHLIGHT_ID = "pending_highlight_link_id"
    private const val PREF_KEY_PENDING_OPEN_TAB = "pending_open_tab"
    private const val PREF_KEY_PENDING_OPEN_URL = "pending_open_url"
    private const val PREF_KEY_PENDING_OPEN_SHEET = "pending_open_sheet"

    const val MAX_HISTORY_ITEMS = 200

    const val NOTIFICATION_ID = 830830
    private const val NOTIFICATION_CHANNEL_ID = "btl_link_channel"
    const val DEFAULT_DOMAIN = "https://btl.dpdns.org"
    const val SECONDARY_DOMAIN = "https://s-url.devs.dev"
    const val ISGD_DOMAIN = "https://is.gd"
    const val VGD_DOMAIN = "https://v.gd"
    val SUPPORTED_DOMAINS = listOf(DEFAULT_DOMAIN, SECONDARY_DOMAIN, ISGD_DOMAIN, VGD_DOMAIN)
    private val THIRD_PARTY_HOSTS = setOf("is.gd", "v.gd")
    private val BLOCKED_CHAIN_HOSTS = setOf(
        "is.gd", "v.gd", "btl.dpdns.org", "s-url.devs.dev",
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly",
        "rb.gy", "shorturl.at", "cutt.ly", "rebrand.ly", "buff.ly", "tiny.cc",
    )
    private val ISGD_ALIAS_PATTERN = Regex("^[a-zA-Z0-9_]{5,30}$")
    // Enforce is.gd / v.gd official limit of max 5 concurrent connections (keep 1 slot headroom).
    private val thirdPartyConcurrency = Semaphore(4)
    const val MAX_ALIAS_LENGTH = 32
    const val MAX_INTENT_URL_LENGTH = 2048
    private val ALIAS_PATTERN = Regex("^[a-zA-Z0-9_-]+$")
    private val TRACKING_KEYS = setOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
        "fbclid", "gclid", "dclid", "igshid", "si", "ref", "ref_src", "feature",
        "_ga", "_gl", "mc_cid", "mc_eid", "yclid", "mkt_tok", "trk",
    )

    sealed class ShortenException(message: String, cause: Throwable? = null) : Exception(message, cause) {
        class LockdownException(message: String = "") : ShortenException(message)
        class SlugConflictException(val slug: String, message: String = "") : ShortenException(message)
        class ReservedAliasException(val slug: String, message: String = "") : ShortenException(message)
        class InvalidUrlException(message: String = "") : ShortenException(message)
        class InvalidAliasException(message: String = "") : ShortenException(message)
        class RateLimitException(message: String = "") : ShortenException(message)
        class ThirdPartyRateLimitException(message: String = "") : ShortenException(message)
        class ChainedShortenerException(message: String = "") : ShortenException(message)
        class ThirdPartyAliasException(message: String = "") : ShortenException(message)
        class ThirdPartyFeatureUnsupportedException(message: String = "") : ShortenException(message)
        class PayloadTooLargeException(message: String = "") : ShortenException(message)
        class NetworkException(val isOffline: Boolean = false, message: String = "") : ShortenException(message)
        class GenericException(message: String, cause: Throwable? = null) : ShortenException(message, cause)
    }

    enum class ThemeMode(val key: String) {
        SYSTEM("system"),
        LIGHT("light"),
        DARK("dark"),
    }

    enum class Expiration(val key: String, val label: String, val seconds: Long) {
        TWENTY_FOUR_HOURS("24h", "24h", 86_400),
        FORTY_EIGHT_HOURS("48h", "48h", 172_800),
        SEVEN_DAYS("7d", "7d", 604_800),
        ONCE("once", "Once", 86_400),
    }

    enum class AliasAvailability {
        EMPTY,
        INVALID,
        CHECKING,
        AVAILABLE,
        TAKEN,
        RESERVED,
        ERROR,
    }

    data class ShortLinkHistoryItem(
        val id: String = UUID.randomUUID().toString(),
        val originalUrl: String,
        val shortUrl: String,
        val slug: String = "",
        val deleteToken: String = "",
        val expirationKey: String,
        val createdAt: Long = System.currentTimeMillis(),
        val expiresAt: Long = 0,
        val isOneTime: Boolean = false,
        val isPasswordProtected: Boolean = false,
        val isServerExpired: Boolean = false,
    ) {
        fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
            isServerExpired || (expiresAt > 0 && nowMs > expiresAt)

        fun getRemainingTimeLabel(
            context: Context,
            nowMs: Long = System.currentTimeMillis(),
        ): String {
            if (isExpired(nowMs)) return context.getString(R.string.shorten_status_expired)
            if (expiresAt == 0L) return context.getString(R.string.shorten_permanent)
            val diffMs = expiresAt - nowMs
            val totalSeconds = diffMs / 1000
            val days = totalSeconds / 86_400
            val hours = (totalSeconds % 86_400) / 3600
            val minutes = (totalSeconds % 3600) / 60
            val seconds = totalSeconds % 60
            return when {
                days > 0 -> context.getString(R.string.shorten_time_left_dhm, days, hours, minutes)
                hours > 0 -> context.getString(R.string.shorten_time_left_hms, hours, minutes, seconds)
                minutes > 0 -> context.getString(R.string.shorten_time_left_ms, minutes, seconds)
                else -> context.getString(R.string.shorten_time_left_s, seconds)
            }
        }

        fun getCompactRemainingLabel(
            context: Context,
            nowMs: Long = System.currentTimeMillis(),
        ): String {
            if (isExpired(nowMs)) return context.getString(R.string.shorten_status_expired)
            if (expiresAt == 0L) return context.getString(R.string.shorten_permanent)
            val totalMinutes = (expiresAt - nowMs) / 60_000L
            val days = totalMinutes / 1_440L
            val hours = (totalMinutes % 1_440L) / 60L
            val minutes = totalMinutes % 60L
            return when {
                days > 0 -> "${days}d ${hours}h"
                hours > 0 -> "${hours}h ${minutes}m"
                minutes > 0 -> "${minutes}m"
                else -> "<1m"
            }
        }
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun normalizeBaseDomain(raw: String?): String {
        val trimmed = raw?.trim()?.trimEnd('/') ?: ""
        if (trimmed.isBlank()) return DEFAULT_DOMAIN
        return if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun getCustomDomain(context: Context): String =
        normalizeBaseDomain(prefs(context).getString(PREF_KEY_CUSTOM_DOMAIN, DEFAULT_DOMAIN))

    fun setCustomDomain(context: Context, domain: String) {
        val normalized = normalizeBaseDomain(domain)
        prefs(context).edit { putString(PREF_KEY_CUSTOM_DOMAIN, normalized) }
    }

    fun getDefaultExpiration(context: Context): Expiration {
        val key = prefs(context).getString(PREF_KEY_DEFAULT_EXPIRATION, Expiration.TWENTY_FOUR_HOURS.key)
        return Expiration.entries.find { it.key == key } ?: Expiration.TWENTY_FOUR_HOURS
    }

    fun setDefaultExpiration(context: Context, expiration: Expiration) {
        prefs(context).edit { putString(PREF_KEY_DEFAULT_EXPIRATION, expiration.key) }
    }

    fun isAutoStripTrackingEnabled(context: Context): Boolean =
        prefs(context).getBoolean(PREF_KEY_AUTO_STRIP_TRACKING, true)

    fun setAutoStripTrackingEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(PREF_KEY_AUTO_STRIP_TRACKING, enabled) }
    }

    fun isAutoCopyEnabled(context: Context): Boolean =
        prefs(context).getBoolean(PREF_KEY_AUTO_COPY, true)

    fun setAutoCopyEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(PREF_KEY_AUTO_COPY, enabled) }
    }

    fun isNotificationEnabled(context: Context): Boolean =
        prefs(context).getBoolean(PREF_KEY_NOTIFICATIONS_ENABLED, true)

    fun setNotificationEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(PREF_KEY_NOTIFICATIONS_ENABLED, enabled) }
    }

    fun isShowHistoryInShareSheetEnabled(context: Context): Boolean =
        prefs(context).getBoolean(PREF_KEY_SHARE_SHEET_HISTORY, true)

    fun setShowHistoryInShareSheetEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(PREF_KEY_SHARE_SHEET_HISTORY, enabled) }
    }

    fun isShareSheetSimpleModeEnabled(context: Context): Boolean =
        prefs(context).getBoolean(PREF_KEY_SHARE_SHEET_SIMPLE, true)

    fun setShareSheetSimpleModeEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(PREF_KEY_SHARE_SHEET_SIMPLE, enabled) }
    }

    fun isShareSheetAutoCloseEnabled(context: Context): Boolean =
        prefs(context).getBoolean(PREF_KEY_SHARE_SHEET_AUTO_CLOSE, false)

    fun setShareSheetAutoCloseEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(PREF_KEY_SHARE_SHEET_AUTO_CLOSE, enabled) }
    }

    fun isAnonymousThirdPartyStatsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(PREF_KEY_ANONYMOUS_TP_STATS, true)

    fun setAnonymousThirdPartyStatsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(PREF_KEY_ANONYMOUS_TP_STATS, enabled) }
    }

    /** Filters epoch-millisecond timestamps to those inside the rolling 1-hour window. */
    fun pruneHourlyTimestamps(timestamps: List<Long>, nowMs: Long = System.currentTimeMillis()): List<Long> =
        timestamps.filter { it in (nowMs - TP_HOUR_WINDOW_MS + 1)..nowMs }.sorted()

    fun getThirdPartyHourlyUsage(context: Context, nowMs: Long = System.currentTimeMillis()): Int {
        val raw = prefs(context).getString(PREF_KEY_TP_HOURLY_TIMESTAMPS, "").orEmpty()
        val parsed = raw.split(',').mapNotNull { it.trim().toLongOrNull() }
        val active = pruneHourlyTimestamps(parsed, nowMs)
        if (active.size != parsed.size) {
            prefs(context).edit { putString(PREF_KEY_TP_HOURLY_TIMESTAMPS, active.joinToString(",")) }
        }
        return active.size
    }

    private fun recordThirdPartyHourlyUsage(context: Context, nowMs: Long = System.currentTimeMillis()) {
        val raw = prefs(context).getString(PREF_KEY_TP_HOURLY_TIMESTAMPS, "").orEmpty()
        val parsed = raw.split(',').mapNotNull { it.trim().toLongOrNull() }
        val updated = pruneHourlyTimestamps(parsed, nowMs) + nowMs
        prefs(context).edit { putString(PREF_KEY_TP_HOURLY_TIMESTAMPS, updated.joinToString(",")) }
    }

    fun recordEssentialsIntent(
        context: Context,
        isTest: Boolean = false,
        timestampMs: Long = System.currentTimeMillis(),
    ) {
        prefs(context).edit {
            putLong(PREF_KEY_LAST_ESSENTIALS_INTENT_AT, timestampMs)
            putBoolean(PREF_KEY_LAST_ESSENTIALS_INTENT_IS_TEST, isTest)
        }
    }

    fun getLastEssentialsIntentAt(context: Context): Long =
        prefs(context).getLong(PREF_KEY_LAST_ESSENTIALS_INTENT_AT, 0L)

    fun isLastEssentialsIntentTest(context: Context): Boolean =
        prefs(context).getBoolean(PREF_KEY_LAST_ESSENTIALS_INTENT_IS_TEST, false)

    fun getThemeMode(context: Context): ThemeMode {
        val key = prefs(context).getString(PREF_KEY_THEME_MODE, ThemeMode.SYSTEM.key)
        return ThemeMode.entries.find { it.key == key } ?: ThemeMode.SYSTEM
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        prefs(context).edit { putString(PREF_KEY_THEME_MODE, mode.key) }
    }

    fun isDynamicColorEnabled(context: Context): Boolean =
        prefs(context).getBoolean(PREF_KEY_DYNAMIC_COLOR, true)

    fun setDynamicColorEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(PREF_KEY_DYNAMIC_COLOR, enabled) }
    }

    fun isPitchBlackEnabled(context: Context): Boolean =
        prefs(context).getBoolean(PREF_KEY_PITCH_BLACK, false)

    fun setPitchBlackEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(PREF_KEY_PITCH_BLACK, enabled) }
    }

    fun isMonochromeEnabled(context: Context): Boolean =
        prefs(context).getBoolean(PREF_KEY_MONOCHROME, true)

    fun setMonochromeEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(PREF_KEY_MONOCHROME, enabled) }
    }

    fun isOnboardingCompleted(context: Context): Boolean =
        prefs(context).getBoolean(PREF_KEY_ONBOARDING_DONE, false)

    fun setOnboardingCompleted(context: Context, completed: Boolean) {
        prefs(context).edit { putBoolean(PREF_KEY_ONBOARDING_DONE, completed) }
    }

    fun setPendingNavigation(context: Context, tab: Int, highlightLinkId: String? = null) {
        prefs(context).edit {
            putInt(PREF_KEY_PENDING_OPEN_TAB, tab)
            if (highlightLinkId != null) {
                putString(PREF_KEY_PENDING_HIGHLIGHT_ID, highlightLinkId)
            } else {
                remove(PREF_KEY_PENDING_HIGHLIGHT_ID)
            }
        }
    }

    fun consumePendingOpenTab(context: Context): Int? {
        val p = prefs(context)
        if (!p.contains(PREF_KEY_PENDING_OPEN_TAB)) return null
        val tab = p.getInt(PREF_KEY_PENDING_OPEN_TAB, 0)
        p.edit { remove(PREF_KEY_PENDING_OPEN_TAB) }
        return tab
    }

    fun consumePendingHighlightId(context: Context): String? {
        val p = prefs(context)
        val id = p.getString(PREF_KEY_PENDING_HIGHLIGHT_ID, null) ?: return null
        p.edit { remove(PREF_KEY_PENDING_HIGHLIGHT_ID) }
        return id
    }

    fun setPendingOpenUrl(context: Context, url: String) {
        prefs(context).edit { putString(PREF_KEY_PENDING_OPEN_URL, url) }
    }

    fun consumePendingOpenUrl(context: Context): String? {
        val p = prefs(context)
        val url = p.getString(PREF_KEY_PENDING_OPEN_URL, null) ?: return null
        p.edit { remove(PREF_KEY_PENDING_OPEN_URL) }
        return url
    }

    fun setPendingOpenSheet(context: Context, open: Boolean) {
        prefs(context).edit { putBoolean(PREF_KEY_PENDING_OPEN_SHEET, open) }
    }

    fun consumePendingOpenSheet(context: Context): Boolean {
        val p = prefs(context)
        if (!p.getBoolean(PREF_KEY_PENDING_OPEN_SHEET, false)) return false
        p.edit { remove(PREF_KEY_PENDING_OPEN_SHEET) }
        return true
    }

    fun registerHistoryListener(
        context: Context,
        onChanged: () -> Unit,
    ): SharedPreferences.OnSharedPreferenceChangeListener {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChanged() }
        prefs(context).registerOnSharedPreferenceChangeListener(listener)
        return listener
    }

    fun unregisterHistoryListener(
        context: Context,
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) {
        prefs(context).unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun showShortLinkNotification(
        context: Context,
        shortUrl: String,
        expiration: Expiration = Expiration.TWENTY_FOUR_HOURS,
        labelOverride: String? = null,
    ) {
        if (!isNotificationEnabled(context)) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!hasPermission) return
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            context.getString(R.string.tile_url_shortener),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.tile_url_shortener_subtitle)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)

        val copyIntent = Intent(context, ShortenerActionReceiver::class.java).apply {
            action = ShortenerActionReceiver.ACTION_COPY
            putExtra(ShortenerActionReceiver.EXTRA_URL, shortUrl)
            putExtra(ShortenerActionReceiver.EXTRA_NOTIFICATION_ID, NOTIFICATION_ID)
        }
        val copyPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            copyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val shareIntent = Intent(context, ShortenerActionReceiver::class.java).apply {
            action = ShortenerActionReceiver.ACTION_SHARE
            putExtra(ShortenerActionReceiver.EXTRA_URL, shortUrl)
            putExtra(ShortenerActionReceiver.EXTRA_NOTIFICATION_ID, NOTIFICATION_ID)
        }
        val sharePendingIntent = PendingIntent.getBroadcast(
            context,
            2,
            shareIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val openPendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(Intent.ACTION_VIEW, shortUrl.toUri()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.rounded_link_24)
            .setContentTitle("${context.getString(R.string.shorten_url_title)} (${labelOverride ?: expiration.label})")
            .setContentText(shortUrl)
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(R.drawable.rounded_content_copy_24, context.getString(R.string.shorten_copy_link), copyPendingIntent)
            .addAction(R.drawable.rounded_share_24, context.getString(R.string.shorten_share_link), sharePendingIntent)
            .build()

        try {
            nm.notify(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            Log.w(TAG, "Could not post short link notification", e)
        }
    }

    fun sanitizeUrl(rawUrl: String): String {
        val clean = rawUrl.trim()
        return if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
            clean
        } else {
            "https://$clean"
        }
    }

    fun extractFirstUrl(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val regex = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
        val match = regex.find(rawText.trim())?.value
        if (match != null) return match.trimEnd('.', ',', ';', '!', ')', ']', '"', '\'')
        val trimmed = rawText.trim()
        return if (!trimmed.contains(" ") && trimmed.contains(".")) trimmed else null
    }

    /**
     * Strictly validates an untrusted URL arriving via an external Intent
     * (e.g. `com.sameerasw.essentials.action.SHORTEN_LINK`).
     * Only accepts `http` / `https`, rejects control characters, and caps length.
     */
    fun extractValidatedHttpUrl(rawText: String?, maxLength: Int = MAX_INTENT_URL_LENGTH): String? {
        if (rawText.isNullOrBlank()) return null
        val trimmed = rawText.trim()
        if (trimmed.length > maxLength) return null
        if (trimmed.any { it.isISOControl() }) return null
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return null
        }
        return try {
            val parsed = URL(trimmed)
            val scheme = parsed.protocol.lowercase()
            if ((scheme == "http" || scheme == "https") && !parsed.host.isNullOrBlank() && !trimmed.any { it.isWhitespace() }) {
                trimmed
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun cleanTrackingParameters(url: String): String {
        return try {
            val uri = sanitizeUrl(url).toUri()
            val builder = uri.buildUpon().clearQuery()
            for (param in uri.queryParameterNames) {
                if (!TRACKING_KEYS.contains(param.lowercase())) {
                    for (value in uri.getQueryParameters(param)) {
                        builder.appendQueryParameter(param, value)
                    }
                }
            }
            builder.build().toString()
        } catch (_: Exception) {
            url
        }
    }

    fun isValidAliasFormat(alias: String): Boolean =
        alias.length in 1..MAX_ALIAS_LENGTH && ALIAS_PATTERN.matches(alias)

    fun isValidThirdPartyAlias(alias: String): Boolean = ISGD_ALIAS_PATTERN.matches(alias)

    fun hostOf(rawUrl: String): String? = try {
        URL(normalizeBaseDomain(rawUrl)).host.lowercase().trimEnd('.')
            .takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }

    fun isThirdPartyDomain(domain: String): Boolean = hostOf(domain) in THIRD_PARTY_HOSTS

    /** Strips `http://` or `https://` for cleaner UI display while keeping full URLs for actions. */
    fun formatDisplayUrl(rawUrl: String): String =
        rawUrl.trim().removePrefix("https://").removePrefix("http://")

    /**
     * Returns true only when the link belongs to a first-party BTL domain, still has a delete
     * token, has a non-empty slug, and has not already expired.
     */
    fun canDeleteRemotely(
        item: ShortLinkHistoryItem,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean {
        val slug = item.slug.ifBlank { extractSlugFromUrl(item.shortUrl).orEmpty() }
        return !isThirdPartyDomain(item.shortUrl) &&
            item.deleteToken.isNotBlank() &&
            slug.isNotBlank() &&
            !item.isExpired(nowMs)
    }

    /**
     * Prevents chaining URL shorteners, which is prohibited by is.gd / v.gd terms of service.
     */
    fun isBlockedShortenerTarget(rawUrl: String): Boolean {
        val host = hostOf(rawUrl) ?: return false
        return BLOCKED_CHAIN_HOSTS.any { blocked -> host == blocked || host.endsWith(".$blocked") }
    }

    fun mapErrorStringRes(error: Throwable): Int = when (error) {
        is ShortenException.LockdownException -> R.string.shorten_error_lockdown
        is ShortenException.ReservedAliasException -> R.string.shorten_error_reserved_alias
        is ShortenException.SlugConflictException -> R.string.shorten_error_slug_conflict
        is ShortenException.InvalidUrlException -> R.string.shorten_error_invalid_url
        is ShortenException.InvalidAliasException -> R.string.shorten_error_invalid_alias
        is ShortenException.ThirdPartyAliasException -> R.string.shorten_error_third_party_alias
        is ShortenException.ChainedShortenerException -> R.string.shorten_error_chained_url
        is ShortenException.ThirdPartyFeatureUnsupportedException -> R.string.shorten_error_third_party_unsupported
        is ShortenException.ThirdPartyRateLimitException -> R.string.shorten_error_third_party_rate_limit
        is ShortenException.RateLimitException -> R.string.shorten_error_rate_limit
        is ShortenException.PayloadTooLargeException -> R.string.shorten_error_payload_too_large
        is ShortenException.NetworkException -> R.string.shorten_error_network
        else -> R.string.shorten_error_generic
    }

    suspend fun checkAliasAvailability(
        rawSlug: String,
        customDomain: String? = null,
        context: Context? = null,
    ): AliasAvailability = withContext(Dispatchers.IO) {
        val slug = rawSlug.trim()
        if (slug.isEmpty()) return@withContext AliasAvailability.EMPTY
        if (!isValidAliasFormat(slug)) return@withContext AliasAvailability.INVALID

        val domain = normalizeBaseDomain(customDomain?.takeIf { it.isNotBlank() } ?: context?.let { getCustomDomain(it) })
        if (isThirdPartyDomain(domain)) return@withContext AliasAvailability.EMPTY
        try {
            val encoded = URLEncoder.encode(slug, "UTF-8")
            val conn = (URL("$domain/api/alias/$encoded").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("X-Client-App", "BTL-link")
                setRequestProperty("Connection", "close")
                connectTimeout = 6_000
                readTimeout = 6_000
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            val json = try { JSONObject(body) } catch (_: Exception) { null }
            val reason = json?.optString("reason").orEmpty()
            return@withContext when {
                code in 200..299 && json?.optBoolean("available") == true -> AliasAvailability.AVAILABLE
                reason == "reserved" -> AliasAvailability.RESERVED
                reason == "taken" || code == 409 -> AliasAvailability.TAKEN
                reason == "invalid" || code == 400 -> AliasAvailability.INVALID
                else -> AliasAvailability.ERROR
            }
        } catch (_: Exception) {
            AliasAvailability.ERROR
        }
    }

    fun extractSlugFromUrl(shortUrl: String): String? = try {
        val rawPath = URL(shortUrl.trim()).path.trim('/')
        rawPath.takeIf { it.isNotBlank() && isValidAliasFormat(it) }
    } catch (_: Exception) {
        null
    }

    private fun parseErrorMessage(conn: HttpURLConnection): String? = try {
        val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: return null
        JSONObject(errBody).optString("error").takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }

    suspend fun shortenUrl(
        url: String,
        expiration: Expiration = Expiration.TWENTY_FOUR_HOURS,
        customSlug: String? = null,
        passcode: String? = null,
        stripTrackingOverride: Boolean? = null,
        customDomain: String? = null,
        context: Context? = null,
        clientAppHeader: String = "BTL-link",
        autoCopyOnSuccess: Boolean = false,
    ): String = withContext(Dispatchers.IO) {
        val rawClean = url.trim()
        if (rawClean.isBlank() || (!rawClean.startsWith("http://", ignoreCase = true) && !rawClean.startsWith("https://", ignoreCase = true) && !rawClean.contains("."))) {
            throw ShortenException.InvalidUrlException()
        }

        val trimmedSlug = customSlug?.trim()?.takeIf { it.isNotBlank() }
        val trimmedPasscode = passcode?.trim()?.takeIf { it.isNotBlank() }
        val shouldClean = stripTrackingOverride ?: context?.let { isAutoStripTrackingEnabled(it) } ?: true
        val cleanedUrl = if (shouldClean) cleanTrackingParameters(rawClean) else sanitizeUrl(rawClean)
        val baseDomain = normalizeBaseDomain(customDomain?.takeIf { it.isNotBlank() } ?: context?.let { getCustomDomain(it) })

        if (isThirdPartyDomain(baseDomain)) {
            if (trimmedPasscode != null) {
                throw ShortenException.ThirdPartyFeatureUnsupportedException()
            }
            if (isBlockedShortenerTarget(cleanedUrl)) {
                throw ShortenException.ChainedShortenerException()
            }
            if (trimmedSlug != null && !isValidThirdPartyAlias(trimmedSlug)) {
                throw ShortenException.ThirdPartyAliasException()
            }
            return@withContext shortenWithIsGdFamily(
                baseDomain = baseDomain,
                cleanedUrl = cleanedUrl,
                customSlug = trimmedSlug,
                context = context,
                autoCopyOnSuccess = autoCopyOnSuccess,
            )
        }

        if (trimmedSlug != null && !isValidAliasFormat(trimmedSlug)) {
            throw ShortenException.InvalidAliasException()
        }
        val now = System.currentTimeMillis()
        var expiresAt = now + expiration.seconds * 1000
        var finalShortUrl: String? = null
        var createdSlug = ""
        var createdDeleteToken = ""
        var isOneTime = expiration == Expiration.ONCE
        var isProtected = trimmedPasscode != null

        try {
            val conn = (URL("$baseDomain/api/shorten").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("X-Client-App", clientAppHeader)
                setRequestProperty("Connection", "close")
                connectTimeout = 10_000
                readTimeout = 10_000
                instanceFollowRedirects = false
                doOutput = true
            }

            val payload = JSONObject().apply {
                put("url", cleanedUrl)
                put("expiration", expiration.key)
                put("domain", baseDomain)
                if (trimmedSlug != null) put("customSlug", trimmedSlug)
                if (trimmedPasscode != null) put("passcode", trimmedPasscode)
                put("stripTracking", shouldClean)
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val responseCode = conn.responseCode
            if (responseCode in 200..299) {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                finalShortUrl = json.optString("shortUrl").takeIf { it.isNotBlank() }
                createdSlug = json.optString("slug").takeIf { it.isNotBlank() }
                    ?: finalShortUrl?.let { extractSlugFromUrl(it) }.orEmpty()
                createdDeleteToken = json.optString("deleteToken")
                val serverExpiresAt = json.optLong("expiresAt", 0L)
                if (serverExpiresAt > 0L) expiresAt = serverExpiresAt
                if (json.has("oneTime")) isOneTime = json.optBoolean("oneTime", isOneTime)
                if (json.optBoolean("isPasswordProtected")) isProtected = true
            } else {
                val errMsg = parseErrorMessage(conn).orEmpty()
                throw when (responseCode) {
                    503 -> ShortenException.LockdownException(errMsg)
                    403 -> ShortenException.ReservedAliasException(trimmedSlug.orEmpty(), errMsg)
                    409 -> ShortenException.SlugConflictException(trimmedSlug.orEmpty(), errMsg)
                    413 -> ShortenException.PayloadTooLargeException(errMsg)
                    400 -> ShortenException.InvalidUrlException(errMsg)
                    429 -> ShortenException.RateLimitException(errMsg)
                    else -> ShortenException.GenericException(errMsg)
                }
            }
        } catch (e: ShortenException) {
            throw e
        } catch (_: java.net.UnknownHostException) {
            throw ShortenException.NetworkException(isOffline = true)
        } catch (_: java.net.SocketTimeoutException) {
            throw ShortenException.NetworkException(isOffline = false)
        } catch (e: Exception) {
            throw ShortenException.GenericException(e.message.orEmpty(), e)
        }

        val resultUrl = finalShortUrl ?: throw ShortenException.GenericException("")
        if (context != null) {
            saveToHistory(
                context = context,
                item = ShortLinkHistoryItem(
                    originalUrl = cleanedUrl,
                    shortUrl = resultUrl,
                    slug = createdSlug.ifBlank { extractSlugFromUrl(resultUrl).orEmpty() },
                    deleteToken = createdDeleteToken,
                    expirationKey = expiration.key,
                    createdAt = now,
                    expiresAt = expiresAt,
                    isOneTime = isOneTime,
                    isPasswordProtected = isProtected,
                ),
            )
            if (autoCopyOnSuccess && isAutoCopyEnabled(context)) {
                withContext(Dispatchers.Main) {
                    try {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Shortened Link", resultUrl))
                    } catch (_: Exception) {
                    }
                }
            }
            showShortLinkNotification(context, resultUrl, expiration)
        }
        return@withContext resultUrl
    }

    /**
     * Calls is.gd / v.gd directly from the user's device so each user gets their own
     * per-IP hourly quota (200/hr, no stats logging) instead of sharing a server IP.
     */
    private suspend fun shortenWithIsGdFamily(
        baseDomain: String,
        cleanedUrl: String,
        customSlug: String?,
        context: Context?,
        autoCopyOnSuccess: Boolean,
    ): String {
        val expectedHost = hostOf(baseDomain) ?: throw ShortenException.InvalidUrlException()
        val encodedUrl = URLEncoder.encode(cleanedUrl, "UTF-8")
        val aliasQuery = if (customSlug != null) "&shorturl=${URLEncoder.encode(customSlug, "UTF-8")}" else ""
        val endpoint = "https://$expectedHost/create.php?format=json&url=$encodedUrl$aliasQuery"

        val resultUrl = thirdPartyConcurrency.withPermit {
            try {
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Connection", "close")
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    instanceFollowRedirects = false
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                conn.disconnect()

                // Never retry on rate limit (errorcode 3 / HTTP 429 / 502) per is.gd / v.gd policy.
                if (code == 429 || code == 502) {
                    throw ShortenException.ThirdPartyRateLimitException()
                }
                val json = try { JSONObject(body) } catch (_: Exception) { null }
                val shortUrl = json?.optString("shorturl")?.takeIf { it.isNotBlank() }
                if (code in 200..299 && shortUrl != null) {
                    if (!shortUrl.startsWith("https://", ignoreCase = true) || hostOf(shortUrl) != expectedHost) {
                        throw ShortenException.GenericException("Unexpected response host from $expectedHost")
                    }
                    shortUrl
                } else {
                    val errorCode = json?.optInt("errorcode", 0) ?: 0
                    val errMsg = json?.optString("errormessage").orEmpty()
                        .ifBlank { json?.optString("error").orEmpty() }
                    throw when (errorCode) {
                        1 -> ShortenException.InvalidUrlException(errMsg)
                        2 -> if (errMsg.contains("chosen", ignoreCase = true) || errMsg.contains("taken", ignoreCase = true)) {
                            ShortenException.SlugConflictException(customSlug.orEmpty(), errMsg)
                        } else {
                            ShortenException.ThirdPartyAliasException(errMsg)
                        }
                        3 -> ShortenException.ThirdPartyRateLimitException(errMsg)
                        else -> ShortenException.GenericException(errMsg)
                    }
                }
            } catch (e: ShortenException) {
                throw e
            } catch (_: java.net.UnknownHostException) {
                throw ShortenException.NetworkException(isOffline = true)
            } catch (_: java.net.SocketTimeoutException) {
                throw ShortenException.NetworkException(isOffline = false)
            } catch (e: Exception) {
                throw ShortenException.GenericException(e.message.orEmpty(), e)
            }
        }

        if (context != null) {
            saveToHistory(
                context = context,
                item = ShortLinkHistoryItem(
                    originalUrl = cleanedUrl,
                    shortUrl = resultUrl,
                    slug = extractSlugFromUrl(resultUrl).orEmpty(),
                    deleteToken = "",
                    expirationKey = "permanent",
                    createdAt = System.currentTimeMillis(),
                    expiresAt = 0L,
                    isOneTime = false,
                    isPasswordProtected = false,
                ),
            )
            if (autoCopyOnSuccess && isAutoCopyEnabled(context)) {
                withContext(Dispatchers.Main) {
                    try {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Shortened Link", resultUrl))
                    } catch (_: Exception) {
                    }
                }
            }
            showShortLinkNotification(
                context = context,
                shortUrl = resultUrl,
                labelOverride = context.getString(R.string.shorten_permanent),
            )
            recordThirdPartyHourlyUsage(context)
            if (isAnonymousThirdPartyStatsEnabled(context)) {
                reportThirdPartyCreated(expectedHost)
            }
        }
        return resultUrl
    }

    /**
     * Sends a lightweight, anonymous counter ping (`{ "provider": "is.gd" | "v.gd" }`) to BTL-link
     * totals without sending the original URL, short URL, alias, or any user identifier.
     */
    private fun reportThirdPartyCreated(provider: String) {
        if (provider !in THIRD_PARTY_HOSTS) return
        try {
            val payload = JSONObject().put("provider", provider).toString()
            val conn = (URL("$DEFAULT_DOMAIN/api/stats/third-party").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 4_000
                readTimeout = 4_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("X-Client-App", "BTL-link")
                setRequestProperty("Connection", "close")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
            conn.responseCode
            conn.disconnect()
        } catch (_: Exception) {
            // Never fail or block shortening if the anonymous counter ping cannot reach the server.
        }
    }

    fun serializeHistoryToJson(items: List<ShortLinkHistoryItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("originalUrl", item.originalUrl)
                    put("shortUrl", item.shortUrl)
                    put("slug", item.slug)
                    put("deleteToken", item.deleteToken)
                    put("expirationKey", item.expirationKey)
                    put("createdAt", item.createdAt)
                    put("expiresAt", item.expiresAt)
                    put("isOneTime", item.isOneTime)
                    put("isPasswordProtected", item.isPasswordProtected)
                    put("isServerExpired", item.isServerExpired)
                },
            )
        }
        return array.toString()
    }

    fun parseHistoryJson(jsonStr: String?): List<ShortLinkHistoryItem> {
        if (jsonStr.isNullOrBlank()) return emptyList()
        val list = mutableListOf<ShortLinkHistoryItem>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val expKey = obj.optString("expirationKey", Expiration.TWENTY_FOUR_HOURS.key)
                val shortUrl = obj.getString("shortUrl")
                list.add(
                    ShortLinkHistoryItem(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        originalUrl = obj.getString("originalUrl"),
                        shortUrl = shortUrl,
                        slug = obj.optString("slug").takeIf { it.isNotBlank() }
                            ?: extractSlugFromUrl(shortUrl).orEmpty(),
                        deleteToken = obj.optString("deleteToken"),
                        expirationKey = expKey,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        expiresAt = obj.optLong("expiresAt", 0),
                        isOneTime = obj.optBoolean("isOneTime", expKey == Expiration.ONCE.key),
                        isPasswordProtected = obj.optBoolean("isPasswordProtected", false),
                        isServerExpired = obj.optBoolean("isServerExpired", false),
                    ),
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse history", e)
        }
        return list.sortedByDescending { it.createdAt }
    }

    private fun persistHistory(context: Context, items: List<ShortLinkHistoryItem>) {
        prefs(context).edit { putString(PREF_KEY_HISTORY, serializeHistoryToJson(items)) }
    }

    fun getHistoryJson(context: Context): String =
        prefs(context).getString(PREF_KEY_HISTORY, "[]") ?: "[]"

    fun getHistory(context: Context): List<ShortLinkHistoryItem> =
        parseHistoryJson(prefs(context).getString(PREF_KEY_HISTORY, null))

    fun saveToHistory(context: Context, item: ShortLinkHistoryItem) {
        val updated = getHistory(context).filterNot { it.shortUrl == item.shortUrl }.toMutableList()
        updated.add(0, item)
        persistHistory(context, updated.take(MAX_HISTORY_ITEMS))
    }

    private fun originBaseDomain(shortUrl: String, fallbackDomain: String): String = try {
        val parsed = URL(shortUrl)
        val port = if (parsed.port != -1 && parsed.port != parsed.defaultPort) ":${parsed.port}" else ""
        "${parsed.protocol}://${parsed.host}$port"
    } catch (_: Exception) {
        fallbackDomain
    }

    suspend fun refreshHistoryStatuses(context: Context): Boolean = withContext(Dispatchers.IO) {
        val current = getHistory(context)
        val now = System.currentTimeMillis()
        val activeItems = current.filter { !it.isExpired(now) && it.slug.isNotBlank() && !isThirdPartyDomain(it.shortUrl) }
        if (activeItems.isEmpty()) return@withContext false

        val byDomain = activeItems.groupBy { originBaseDomain(it.shortUrl, getCustomDomain(context)) }
        val inactiveSlugs = mutableSetOf<String>()

        for ((domain, domainItems) in byDomain) {
            val slugs = domainItems.map { it.slug }.distinct().take(25)
            if (slugs.isEmpty()) continue
            try {
                val conn = (URL("$domain/api/links/status").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("X-Client-App", "BTL-link")
                    setRequestProperty("Connection", "close")
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    doOutput = true
                }
                val payload = JSONObject().put("slugs", JSONArray(slugs)).toString()
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload); it.flush() }
                if (conn.responseCode in 200..299) {
                    val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    val statuses = json.optJSONObject("statuses")
                    if (statuses != null) {
                        for (slug in slugs) {
                            val st = statuses.optJSONObject(slug)
                            if (st != null && !st.optBoolean("active", true)) {
                                inactiveSlugs.add(slug)
                            }
                        }
                    }
                }
                conn.disconnect()
            } catch (e: Exception) {
                Log.w(TAG, "Failed checking link statuses for $domain", e)
            }
        }

        if (inactiveSlugs.isEmpty()) return@withContext false
        var changed = false
        val updated = current.map { item ->
            if (!item.isServerExpired && item.slug in inactiveSlugs) {
                changed = true
                item.copy(isServerExpired = true)
            } else {
                item
            }
        }
        if (changed) {
            persistHistory(context, updated)
        }
        changed
    }

    suspend fun deleteShortLink(
        context: Context,
        item: ShortLinkHistoryItem,
    ): Boolean = withContext(Dispatchers.IO) {
        val slug = item.slug.ifBlank { extractSlugFromUrl(item.shortUrl).orEmpty() }
        if (canDeleteRemotely(item)) {
            val baseDomain = originBaseDomain(item.shortUrl, getCustomDomain(context))
            val encodedSlug = URLEncoder.encode(slug, "UTF-8")
            try {
                val conn = (URL("$baseDomain/api/links/$encodedSlug").openConnection() as HttpURLConnection).apply {
                    requestMethod = "DELETE"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("X-Client-App", "BTL-link")
                    setRequestProperty("X-Delete-Token", item.deleteToken)
                    setRequestProperty("Connection", "close")
                    connectTimeout = 8_000
                    readTimeout = 8_000
                }
                val code = conn.responseCode
                conn.disconnect()
                if (code !in 200..299 && code != 404) {
                    return@withContext false
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed deleting link from server database", e)
                return@withContext false
            }
        }
        deleteFromHistory(context, item.id)
        true
    }

    suspend fun deleteShortLinkById(context: Context, itemId: String): Boolean {
        val target = getHistory(context).find { it.id == itemId } ?: return true
        return deleteShortLink(context, target)
    }

    suspend fun clearHistoryAndDatabase(context: Context): Boolean {
        val items = getHistory(context)
        val now = System.currentTimeMillis()
        var allSucceeded = true
        for (item in items) {
            if (item.isExpired(now)) {
                deleteFromHistory(context, item.id)
            } else if (!deleteShortLink(context, item)) {
                allSucceeded = false
            }
        }
        return allSucceeded
    }

    fun deleteFromHistory(context: Context, id: String) {
        persistHistory(context, getHistory(context).filterNot { it.id == id })
    }

    fun removeExpiredFromHistory(context: Context): Int {
        val now = System.currentTimeMillis()
        val current = getHistory(context)
        val remaining = current.filterNot { it.isExpired(now) }
        val removedCount = current.size - remaining.size
        if (removedCount > 0) {
            persistHistory(context, remaining)
        }
        return removedCount
    }
}
