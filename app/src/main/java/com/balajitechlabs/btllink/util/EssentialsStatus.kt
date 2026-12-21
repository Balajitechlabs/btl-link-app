package com.balajitechlabs.btllink.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

object EssentialsStatus {
    const val ESSENTIALS_PACKAGE = "com.sameerasw.essentials"
    const val ESSENTIALS_GITHUB_URL = "https://github.com/sameerasw/essentials"

    data class Status(
        val isInstalled: Boolean,
        val versionName: String? = null,
        val versionCode: Long = 0L,
    )

    fun check(context: Context): Status {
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
            )
        } catch (_: Exception) {
            Status(isInstalled = false)
        }
    }

    fun openEssentials(context: Context): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(ESSENTIALS_PACKAGE) ?: return false
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Exception) {
            false
        }
    }
}
