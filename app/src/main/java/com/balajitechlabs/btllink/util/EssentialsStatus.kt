package com.balajitechlabs.btllink.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.net.toUri

object EssentialsStatus {
    const val ESSENTIALS_PACKAGE = "com.sameerasw.essentials"
    const val ISLAND_PACKAGE = "com.sameerasw.island"
    const val ESSENTIALS_GITHUB_URL = "https://github.com/sameerasw/essentials"
    const val ESSENTIALS_LINK_SHORTENERS_URI = "https://sameerasw.com/essentials/open/link-shorteners"

    data class Status(
        val isInstalled: Boolean,
        val versionName: String? = null,
        val versionCode: Long = 0L,
        val isIslandInstalled: Boolean = false,
    )

    fun checkIsland(context: Context): Boolean {
        return try {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(ISLAND_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(ISLAND_PACKAGE, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun check(context: Context): Status {
        val islandInstalled = checkIsland(context)
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(ESSENTIALS_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(ESSENTIALS_PACKAGE, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            Status(
                isInstalled = true,
                versionName = info.versionName,
                versionCode = code,
                isIslandInstalled = islandInstalled,
            )
        } catch (_: Exception) {
            Status(isInstalled = false, isIslandInstalled = islandInstalled)
        }
    }

    fun openEssentials(context: Context): Boolean {
        val deepLink = Intent(Intent.ACTION_VIEW, ESSENTIALS_LINK_SHORTENERS_URI.toUri()).apply {
            setPackage(ESSENTIALS_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(deepLink)
            true
        } catch (_: Exception) {
            val fallback = context.packageManager.getLaunchIntentForPackage(ESSENTIALS_PACKAGE) ?: return false
            try {
                context.startActivity(fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
