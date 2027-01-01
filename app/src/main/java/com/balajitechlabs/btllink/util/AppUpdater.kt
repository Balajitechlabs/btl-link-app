package com.balajitechlabs.btllink.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import com.balajitechlabs.btllink.BuildConfig
import com.balajitechlabs.btllink.MainActivity
import com.balajitechlabs.btllink.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object AppUpdater {
    const val GITHUB_OWNER = "balajitechlabs"
    const val GITHUB_REPO = "btl-link-app"
    const val GITHUB_REPO_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"
    const val RELEASES_URL = "$GITHUB_REPO_URL/releases"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val BACKEND_URL = "https://btl.dpdns.org"
    private const val UPDATE_PREFS = "btl_link_prefs"
    private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_update_version"
    private const val UPDATE_CHANNEL_ID = "btl_link_updates"
    private const val UPDATE_NOTIFICATION_ID = 830831

    /**
     * Posts an update notification once per newly detected version when notification permission
     * is granted. Tapping the notification opens BTL-link directly on the Settings tab.
     */
    fun showUpdateNotification(context: Context, info: UpdateInfo, force: Boolean = false) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val prefs = context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
        if (!force && prefs.getString(KEY_LAST_NOTIFIED_VERSION, null) == info.versionName) {
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            UPDATE_CHANNEL_ID,
            context.getString(R.string.update_notification_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_INITIAL_TAB, 2)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.btl_link_logo)
            .setContentTitle(context.getString(R.string.update_available_title, info.versionName))
            .setContentText(context.getString(R.string.update_notification_body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(UPDATE_NOTIFICATION_ID, notification)
        prefs.edit { putString(KEY_LAST_NOTIFIED_VERSION, info.versionName) }
    }

    data class UpdateInfo(
        val versionName: String,
        val tagName: String,
        val releaseNotes: String,
        val htmlUrl: String,
        val apkDownloadUrl: String?,
        val apkFileName: String?,
        val apkSizeBytes: Long,
    )

    sealed class CheckResult {
        data class UpdateAvailable(val info: UpdateInfo) : CheckResult()
        data class UpToDate(val currentVersion: String, val latestNotes: String, val htmlUrl: String) : CheckResult()
        data class TestingBuild(
            val currentVersion: String,
            val latestVersion: String,
            val latestNotes: String,
            val htmlUrl: String,
        ) : CheckResult()
        data class NoReleaseYet(val message: String) : CheckResult()
        data class Error(val message: String) : CheckResult()
    }

    suspend fun checkForUpdates(): CheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(LATEST_RELEASE_API)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "BTL-link/${BuildConfig.VERSION_NAME}")
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext CheckResult.NoReleaseYet("No published release found yet on GitHub.")
            }
            if (code != HttpURLConnection.HTTP_OK) {
                return@withContext CheckResult.Error("GitHub returned HTTP $code")
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            if (tagName.isEmpty()) {
                return@withContext CheckResult.NoReleaseYet("Latest release has no version tag.")
            }

            val remoteVersion = normalizeVersion(tagName)
            val currentVersion = normalizeVersion(BuildConfig.VERSION_NAME)
            val releaseNotes = json.optString("body").ifBlank { "No release notes provided." }
            val htmlUrl = json.optString("html_url").ifBlank { RELEASES_URL }

            if (isNewerVersion(currentVersion, remoteVersion)) {
                return@withContext CheckResult.TestingBuild(
                    currentVersion = BuildConfig.VERSION_NAME,
                    latestVersion = remoteVersion,
                    latestNotes = releaseNotes,
                    htmlUrl = htmlUrl,
                )
            }

            if (!isNewerVersion(remoteVersion, currentVersion)) {
                return@withContext CheckResult.UpToDate(
                    currentVersion = BuildConfig.VERSION_NAME,
                    latestNotes = releaseNotes,
                    htmlUrl = htmlUrl,
                )
            }

            var apkUrl: String? = null
            var apkName: String? = null
            var apkSize = 0L
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url").takeIf { it.isNotBlank() }
                        apkName = name
                        apkSize = asset.optLong("size", 0L)
                        // Prefer universal apk if multiple exist
                        if (name.contains("universal", ignoreCase = true)) {
                            break
                        }
                    }
                }
            }

            CheckResult.UpdateAvailable(
                UpdateInfo(
                    versionName = remoteVersion,
                    tagName = tagName,
                    releaseNotes = releaseNotes,
                    htmlUrl = htmlUrl,
                    apkDownloadUrl = apkUrl,
                    apkFileName = apkName,
                    apkSizeBytes = apkSize,
                ),
            )
        } catch (e: Exception) {
            CheckResult.Error(e.localizedMessage ?: "Failed to check for updates.")
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        fileName: String,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean up older downloaded APKs
        updatesDir.listFiles()?.forEach { it.delete() }

        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val targetFile = File(updatesDir, safeName)

        var connection: HttpURLConnection? = null
        try {
            var currentUrl = downloadUrl
            var redirects = 0
            while (true) {
                connection?.disconnect()
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "BTL-link/${BuildConfig.VERSION_NAME}")
                }
                connection = conn
                val code = conn.responseCode
                if (code in listOf(
                        HttpURLConnection.HTTP_MOVED_PERM,
                        HttpURLConnection.HTTP_MOVED_TEMP,
                        HttpURLConnection.HTTP_SEE_OTHER,
                        307,
                        308,
                    )
                ) {
                    val location = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("Redirect missing Location header")
                    if (++redirects > 5) {
                        throw IllegalStateException("Too many redirects while downloading update")
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    throw IllegalStateException("Download failed with HTTP $code")
                }
                break
            }

            val finalConn = connection
            val total = finalConn.contentLengthLong
            var downloaded = 0L
            var lastReported = -1f

            finalConn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            val progress = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            if (progress - lastReported >= 0.02f || progress >= 1f) {
                                lastReported = progress
                                withContext(Dispatchers.Main) {
                                    onProgress(progress)
                                }
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (targetFile.length() == 0L || (total > 0 && targetFile.length() != total)) {
                targetFile.delete()
                throw IllegalStateException("Downloaded APK is incomplete")
            }
            targetFile
        } catch (e: Exception) {
            targetFile.delete()
            throw e
        } finally {
            connection?.disconnect()
        }
    }

    fun canInstallUnknownApps(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallUnknownAppsSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "package:${context.packageName}".toUri(),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun installApk(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    internal fun normalizeVersion(raw: String): String {
        return raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = remote.split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
