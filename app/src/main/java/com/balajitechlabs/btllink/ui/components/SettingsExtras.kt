package com.balajitechlabs.btllink.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import java.util.Locale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.balajitechlabs.btllink.BuildConfig
import com.balajitechlabs.btllink.R
import com.balajitechlabs.btllink.data.UrlShortener
import com.balajitechlabs.btllink.util.AppUpdater
import com.balajitechlabs.btllink.util.EssentialsStatus
import com.balajitechlabs.btllink.util.HapticUtil
import android.text.format.DateUtils
import kotlinx.coroutines.launch

private fun isNotificationPermissionGranted(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}

private fun openAppNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        val fallback = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(fallback)
    }
}

private fun openExternalUrl(context: Context, url: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    } catch (_: Exception) {
        Toast.makeText(context, context.getString(R.string.error_no_share_app), Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun SettingsSectionHeader(
    @DrawableRes iconRes: Int,
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = androidx.compose.ui.unit.TextUnit(0.8f, androidx.compose.ui.unit.TextUnitType.Sp),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 8.dp, top = 4.dp),
    )
}

@Composable
fun AppHeroSettingsCard(
    activeLinksCount: Int,
    hasUpdate: Boolean,
    onUpdateClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceBright,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(54.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.btl_link_logo),
                    contentDescription = stringResource(R.string.app_name),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(10.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME} • FOSS • $activeLinksCount active",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(7.dp),
                    ) {}
                    Text(
                        text = if (hasUpdate) "Update ready to install" else "btl.dpdns.org • Connected",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (hasUpdate) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
            if (hasUpdate) {
                FilledTonalButton(
                    onClick = onUpdateClick,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        text = "Install",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
fun EssentialsConnectionRow(
    refreshKey: Int,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val status = remember(refreshKey) { EssentialsStatus.check(context) }
    val lastIntentMs = remember(refreshKey) { UrlShortener.getLastEssentialsIntentAt(context) }
    val lastUsedText = remember(lastIntentMs) {
        if (lastIntentMs > 0L) {
            DateUtils.getRelativeTimeSpanString(
                lastIntentMs,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
            ).toString()
        } else {
            null
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .clickable {
                HapticUtil.performVirtualKeyHaptic(view)
                if (status.isInstalled) {
                    EssentialsStatus.openEssentials(context)
                } else {
                    openExternalUrl(context, EssentialsStatus.ESSENTIALS_GITHUB_URL)
                }
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (status.isInstalled) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            modifier = Modifier.size(38.dp),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.rounded_link_24),
                contentDescription = null,
                tint = if (status.isInstalled) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(9.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (status.isInstalled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                    modifier = Modifier.size(7.dp),
                ) {}
                Text(
                    text = stringResource(
                        if (status.isInstalled) {
                            R.string.essentials_status_connected
                        } else {
                            R.string.essentials_status_not_installed
                        },
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val detail = buildString {
                if (status.isInstalled) {
                    append("Essentials")
                    status.versionName?.let { append(" v$it") }
                    append(" · ")
                    append(stringResource(R.string.essentials_status_intent_ready))
                } else {
                    append(stringResource(R.string.essentials_status_install_hint))
                }
                if (lastUsedText != null) {
                    append("\n")
                    append(stringResource(R.string.essentials_last_triggered, lastUsedText))
                }
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FilledTonalButton(
            onClick = {
                HapticUtil.performVirtualKeyHaptic(view)
                if (status.isInstalled) {
                    EssentialsStatus.openEssentials(context)
                } else {
                    openExternalUrl(context, EssentialsStatus.ESSENTIALS_GITHUB_URL)
                }
            },
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(
                text = stringResource(
                    if (status.isInstalled) R.string.essentials_action_open else R.string.essentials_action_get,
                ),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
fun PermissionManagerSection(
    refreshKey: Int,
) {
    val context = LocalContext.current
    val view = LocalView.current

    var notifGranted by remember(refreshKey) { mutableStateOf(isNotificationPermissionGranted(context)) }
    var installGranted by remember(refreshKey) { mutableStateOf(AppUpdater.canInstallUnknownApps(context)) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notifGranted = granted || isNotificationPermissionGranted(context)
    }

    SettingsSectionHeader(
        iconRes = R.drawable.rounded_shield_24,
        title = stringResource(R.string.settings_section_permissions),
    )

    RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
        PermissionRow(
            iconRes = R.drawable.rounded_notification_settings_24,
            title = stringResource(R.string.perm_notifications_title),
            description = stringResource(R.string.perm_notifications_desc),
            isGranted = notifGranted,
            onActionClick = {
                HapticUtil.performVirtualKeyHaptic(view)
                if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openAppNotificationSettings(context)
                }
            },
        )

        PermissionRow(
            iconRes = R.drawable.rounded_download_24,
            title = stringResource(R.string.perm_install_unknown_title),
            description = stringResource(R.string.perm_install_unknown_desc),
            isGranted = installGranted,
            onActionClick = {
                HapticUtil.performVirtualKeyHaptic(view)
                AppUpdater.openInstallUnknownAppsSettings(context)
            },
        )
    }
}

@Composable
private fun PermissionRow(
    @DrawableRes iconRes: Int,
    title: String,
    description: String,
    isGranted: Boolean,
    onActionClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .clickable(onClick = onActionClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isGranted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            },
            modifier = Modifier.size(38.dp),
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = if (isGranted) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                },
                modifier = Modifier.padding(9.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(
                    if (isGranted) R.string.perm_status_granted else R.string.perm_status_not_granted,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = if (isGranted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
                fontWeight = FontWeight.SemiBold,
            )
        }

        FilledTonalButton(
            onClick = onActionClick,
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(
                text = stringResource(
                    if (isGranted) R.string.perm_action_manage else R.string.perm_action_grant,
                ),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
fun UpdateReleaseDialog(
    info: AppUpdater.UpdateInfo,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    val sizeLabel = if (info.apkSizeBytes > 0L) {
        val mb = info.apkSizeBytes / (1024f * 1024f)
        String.format(Locale.US, " • %.1f MB", mb)
    } else {
        ""
    }

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        icon = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_download_24),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(10.dp),
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.update_available_title, info.versionName),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${info.tagName}$sizeLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = info.releaseNotes,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
                if (isDownloading) {
                    val percent = (downloadProgress * 100).toInt()
                    Text(
                        text = stringResource(R.string.update_downloading, percent),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    LinearProgressIndicator(
                        progress = { downloadProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape),
                    )
                }
            }
        },
        confirmButton = {
            val apkUrl = info.apkDownloadUrl
            val apkName = info.apkFileName
            if (apkUrl != null && apkName != null) {
                Button(
                    enabled = !isDownloading,
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        if (!AppUpdater.canInstallUnknownApps(context)) {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.update_install_permission_needed),
                                Toast.LENGTH_LONG,
                            ).show()
                            AppUpdater.openInstallUnknownAppsSettings(context)
                            return@Button
                        }
                        isDownloading = true
                        downloadProgress = 0f
                        scope.launch {
                            try {
                                val file = AppUpdater.downloadApk(
                                    context = context,
                                    downloadUrl = apkUrl,
                                    fileName = apkName,
                                    onProgress = { downloadProgress = it },
                                )
                                isDownloading = false
                                onDismiss()
                                AppUpdater.installApk(context, file)
                            } catch (_: Exception) {
                                isDownloading = false
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.update_download_failed),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.update_download_install))
                }
            } else {
                Button(
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        openExternalUrl(context, info.htmlUrl)
                        onDismiss()
                    },
                ) {
                    Text(stringResource(R.string.update_open_releases))
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isDownloading,
                onClick = onDismiss,
            ) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
fun AppUpdateSection(
    onUpdateFound: ((AppUpdater.UpdateInfo) -> Unit)? = null,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var isChecking by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var availableUpdate by remember { mutableStateOf<AppUpdater.UpdateInfo?>(null) }

    SettingsSectionHeader(
        iconRes = R.drawable.rounded_download_24,
        title = stringResource(R.string.settings_section_updates),
    )

    RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceBright)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_download_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(9.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.update_check_title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = stringResource(R.string.update_check_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            statusText?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (isChecking) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        isChecking = true
                        statusText = resources.getString(R.string.update_checking)
                        scope.launch {
                            when (val result = AppUpdater.checkForUpdates()) {
                                is AppUpdater.CheckResult.UpdateAvailable -> {
                                    availableUpdate = result.info
                                    onUpdateFound?.invoke(result.info)
                                    statusText = resources.getString(
                                        R.string.update_available_title,
                                        result.info.versionName,
                                    )
                                }
                                is AppUpdater.CheckResult.UpToDate -> {
                                    statusText = resources.getString(
                                        R.string.update_up_to_date,
                                        result.currentVersion,
                                    )
                                }
                                is AppUpdater.CheckResult.NoReleaseYet -> {
                                    statusText = result.message
                                }
                                is AppUpdater.CheckResult.Error -> {
                                    statusText = result.message
                                }
                            }
                            isChecking = false
                        }
                    },
                    enabled = !isChecking,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.update_check_title))
                }

                FilledTonalButton(
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        openExternalUrl(context, AppUpdater.RELEASES_URL)
                    },
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(stringResource(R.string.update_open_releases))
                }
            }
        }
    }

    availableUpdate?.let { info ->
        UpdateReleaseDialog(
            info = info,
            onDismiss = { availableUpdate = null },
        )
    }
}

@Composable
fun AboutSection() {
    val context = LocalContext.current
    val view = LocalView.current

    SettingsSectionHeader(
        iconRes = R.drawable.rounded_link_24,
        title = stringResource(R.string.settings_section_about),
    )

    RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceBright)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.btl_link_logo),
                        contentDescription = stringResource(R.string.app_name),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(8.dp),
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${stringResource(R.string.about_version_label, BuildConfig.VERSION_NAME)} • ${stringResource(R.string.about_foss_badge)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        AboutLinkRow(
            iconRes = R.drawable.rounded_link_24,
            title = stringResource(R.string.about_github_title),
            description = stringResource(R.string.about_github_desc),
            onClick = {
                HapticUtil.performVirtualKeyHaptic(view)
                openExternalUrl(context, AppUpdater.GITHUB_REPO_URL)
            },
        )

        AboutLinkRow(
            iconRes = R.drawable.rounded_open_in_browser_24,
            title = stringResource(R.string.about_backend_title),
            description = stringResource(R.string.about_backend_desc),
            onClick = {
                HapticUtil.performVirtualKeyHaptic(view)
                openExternalUrl(context, AppUpdater.BACKEND_URL)
            },
        )
    }
}

@Composable
private fun AboutLinkRow(
    @DrawableRes iconRes: Int,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
