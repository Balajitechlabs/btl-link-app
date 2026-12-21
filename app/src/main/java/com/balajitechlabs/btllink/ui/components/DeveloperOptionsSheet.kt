package com.balajitechlabs.btllink.ui.components

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.balajitechlabs.btllink.BuildConfig
import com.balajitechlabs.btllink.R
import com.balajitechlabs.btllink.ShareShortenActivity
import com.balajitechlabs.btllink.data.UrlShortener
import com.balajitechlabs.btllink.util.AppUpdater
import com.balajitechlabs.btllink.util.EssentialsStatus
import com.balajitechlabs.btllink.util.HapticUtil
import android.text.format.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private suspend fun fetchBackendHealth(baseDomain: String): String = withContext(Dispatchers.IO) {
    var conn: HttpURLConnection? = null
    try {
        val url = URL("${baseDomain.trimEnd('/')}/api/health")
        conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
        }
        val code = conn.responseCode
        if (code == HttpURLConnection.HTTP_OK) {
            "Connected (200)"
        } else {
            "HTTP $code"
        }
    } catch (e: Exception) {
        "Error: ${e.localizedMessage ?: "unreachable"}"
    } finally {
        conn?.disconnect()
    }
}

private fun hasNotificationAccess(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperOptionsSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    var domainInput by remember { mutableStateOf(UrlShortener.getCustomDomain(context)) }
    var healthStatus by remember { mutableStateOf<String?>(null) }
    var isCheckingHealth by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

    val notifGranted = remember { hasNotificationAccess(context) }
    val installGranted = remember { AppUpdater.canInstallUnknownApps(context) }
    val essentialsStatus = remember { EssentialsStatus.check(context) }
    val lastEssentialsAt = remember { UrlShortener.getLastEssentialsIntentAt(context) }
    val lastEssentialsIsTest = remember { UrlShortener.isLastEssentialsIntentTest(context) }

    val diagnosticsText = remember(domainInput, notifGranted, installGranted, essentialsStatus, lastEssentialsAt, lastEssentialsIsTest) {
        val lastTrigger = if (lastEssentialsAt > 0L) {
            val rel = DateUtils.getRelativeTimeSpanString(
                lastEssentialsAt,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
            ).toString()
            if (lastEssentialsIsTest) "$rel (test)" else rel
        } else {
            "never"
        }
        buildString {
            appendLine("App: ${BuildConfig.APPLICATION_ID}")
            appendLine("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Backend: ${domainInput.trim()}")
            appendLine("Intent: ${ShareShortenActivity.ACTION_ESSENTIALS_SHORTEN_LINK}")
            appendLine(
                "Essentials: ${if (essentialsStatus.isInstalled) "installed (v${essentialsStatus.versionName ?: "?"})" else "not installed"}",
            )
            appendLine("Last SHORTEN_LINK: $lastTrigger")
            appendLine("Notifications: ${if (notifGranted) "granted" else "denied"}")
            appendLine("Install Unknown Apps: ${if (installGranted) "granted" else "denied"}")
        }.trim()
    }

    BtlBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = scheme.surfaceContainer,
        scrollState = rememberScrollState(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = scheme.primaryContainer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_bolt_24),
                        contentDescription = null,
                        tint = scheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.dev_options_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.dev_options_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }

            DevSectionLabel(stringResource(R.string.dev_options_section_tests))
            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                DevActionRow(
                    iconRes = R.drawable.rounded_link_24,
                    title = stringResource(R.string.dev_test_intent_title),
                    subtitle = ShareShortenActivity.ACTION_ESSENTIALS_SHORTEN_LINK,
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        val testIntent = Intent(ShareShortenActivity.ACTION_ESSENTIALS_SHORTEN_LINK)
                            .setPackage(context.packageName)
                            .putExtra(Intent.EXTRA_TEXT, "https://github.com/balajitechlabs/btl-link-app?utm_source=essentials")
                            .putExtra(ShareShortenActivity.EXTRA_IS_TEST, true)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        onDismiss()
                        runCatching { context.startActivity(testIntent) }
                    },
                )

                DevActionRow(
                    iconRes = R.drawable.rounded_visibility_24,
                    title = stringResource(R.string.dev_replay_onboarding_title),
                    subtitle = stringResource(R.string.dev_replay_onboarding_sub),
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        onDismiss()
                        UrlShortener.setOnboardingCompleted(context, false)
                    },
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(scheme.surfaceBright)
                        .clickable(enabled = !isCheckingHealth) {
                            HapticUtil.performVirtualKeyHaptic(view)
                            isCheckingHealth = true
                            healthStatus = "Checking ${UrlShortener.getCustomDomain(context)}/api/health…"
                            scope.launch {
                                healthStatus = fetchBackendHealth(UrlShortener.getCustomDomain(context))
                                isCheckingHealth = false
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_shield_24),
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.dev_health_check_title),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = healthStatus ?: "${UrlShortener.getCustomDomain(context)}/api/health",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (healthStatus != null) scheme.primary else scheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (isCheckingHealth) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(scheme.surfaceBright)
                        .clickable(enabled = !isCheckingUpdate) {
                            HapticUtil.performVirtualKeyHaptic(view)
                            isCheckingUpdate = true
                            updateStatus = "Checking GitHub API…"
                            scope.launch {
                                updateStatus = when (val res = AppUpdater.checkForUpdates()) {
                                    is AppUpdater.CheckResult.UpdateAvailable -> "Update available: ${res.info.tagName}"
                                    is AppUpdater.CheckResult.TestingBuild -> "Testing build v${res.currentVersion} (latest: v${res.latestVersion})"
                                    is AppUpdater.CheckResult.UpToDate -> "Up to date (v${res.currentVersion})"
                                    is AppUpdater.CheckResult.NoReleaseYet -> res.message
                                    is AppUpdater.CheckResult.Error -> "Error: ${res.message}"
                                }
                                isCheckingUpdate = false
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_download_24),
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.dev_update_ping_title),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = updateStatus ?: "${AppUpdater.GITHUB_OWNER}/${AppUpdater.GITHUB_REPO}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (updateStatus != null) scheme.primary else scheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (isCheckingUpdate) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            DevSectionLabel(stringResource(R.string.dev_options_section_backend))
            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(scheme.surfaceBright)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.dev_backend_url_label)) },
                        placeholder = { Text(UrlShortener.DEFAULT_DOMAIN) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                UrlShortener.setCustomDomain(context, domainInput)
                                domainInput = UrlShortener.getCustomDomain(context)
                                healthStatus = null
                                Toast.makeText(
                                    context,
                                    "Saved: $domainInput",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Save")
                        }
                        FilledTonalButton(
                            onClick = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                UrlShortener.setCustomDomain(context, UrlShortener.DEFAULT_DOMAIN)
                                domainInput = UrlShortener.DEFAULT_DOMAIN
                                healthStatus = null
                                Toast.makeText(
                                    context,
                                    "Reset to ${UrlShortener.DEFAULT_DOMAIN}",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }

            DevSectionLabel("Essentials Intents")
            val pkg = BuildConfig.APPLICATION_ID
            val action = ShareShortenActivity.ACTION_ESSENTIALS_SHORTEN_LINK
            val directAdb = "adb shell am start -a $action -p $pkg --es android.intent.extra.TEXT \"https://example.com\" --ez ${ShareShortenActivity.EXTRA_DIRECT_SHORTEN} true --es ${ShareShortenActivity.EXTRA_EXPIRATION} \"24h\" --ez ${ShareShortenActivity.EXTRA_AUTO_COPY} true"
            val sheetAdb = "adb shell am start -a $action -p $pkg --es android.intent.extra.TEXT \"https://example.com\" --ez ${ShareShortenActivity.EXTRA_DIRECT_SHORTEN} false"
            val settingsAdb = "adb shell am start -n $pkg/.MainActivity --ez ${com.balajitechlabs.btllink.MainActivity.EXTRA_ESSENTIALS_OPEN_SETTINGS} true"

            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                DevIntentCard(
                    title = "Direct Shorten",
                    adbCommand = directAdb,
                    onCopy = { cmd ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("Direct Shorten ADB", cmd))
                        Toast.makeText(context, resources.getString(R.string.action_copy_clipboard), Toast.LENGTH_SHORT).show()
                    },
                    onTest = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        val i = Intent(action)
                            .setPackage(pkg)
                            .putExtra(Intent.EXTRA_TEXT, "https://github.com/balajitechlabs/btl-link-app")
                            .putExtra(ShareShortenActivity.EXTRA_DIRECT_SHORTEN, true)
                            .putExtra(ShareShortenActivity.EXTRA_EXPIRATION, "24h")
                            .putExtra(ShareShortenActivity.EXTRA_AUTO_COPY, true)
                            .putExtra(ShareShortenActivity.EXTRA_IS_TEST, true)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        onDismiss()
                        runCatching { context.startActivity(i) }
                    },
                )

                DevIntentCard(
                    title = "Open Sheet",
                    adbCommand = sheetAdb,
                    onCopy = { cmd ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("Open Sheet ADB", cmd))
                        Toast.makeText(context, resources.getString(R.string.action_copy_clipboard), Toast.LENGTH_SHORT).show()
                    },
                    onTest = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        val i = Intent(action)
                            .setPackage(pkg)
                            .putExtra(Intent.EXTRA_TEXT, "https://github.com/balajitechlabs/btl-link-app?utm_source=essentials")
                            .putExtra(ShareShortenActivity.EXTRA_DIRECT_SHORTEN, false)
                            .putExtra(ShareShortenActivity.EXTRA_IS_TEST, true)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        onDismiss()
                        runCatching { context.startActivity(i) }
                    },
                )

                DevIntentCard(
                    title = "Open Settings",
                    adbCommand = settingsAdb,
                    onCopy = { cmd ->
                        HapticUtil.performVirtualKeyHaptic(view)
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("Open Settings ADB", cmd))
                        Toast.makeText(context, resources.getString(R.string.action_copy_clipboard), Toast.LENGTH_SHORT).show()
                    },
                    onTest = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        val i = Intent(context, com.balajitechlabs.btllink.MainActivity::class.java)
                            .putExtra(com.balajitechlabs.btllink.MainActivity.EXTRA_ESSENTIALS_OPEN_SETTINGS, true)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        onDismiss()
                        runCatching { context.startActivity(i) }
                    },
                )
            }

            DevSectionLabel(stringResource(R.string.dev_options_section_diagnostics))
            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(scheme.surfaceBright)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = diagnosticsText,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = scheme.onSurfaceVariant,
                    )
                    FilledTonalButton(
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("BTL-link Diagnostics", diagnosticsText))
                            Toast.makeText(
                                context,
                                resources.getString(R.string.action_copy_clipboard),
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.dev_copy_diagnostics))
                    }
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_close))
            }
        }
    }
}

@Composable
private fun DevSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp),
    )
}

@Composable
private fun DevActionRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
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
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DevIntentCard(
    title: String,
    adbCommand: String,
    onCopy: (String) -> Unit,
    onTest: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(scheme.surfaceBright)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        FilledTonalButton(
            onClick = { onCopy(adbCommand) },
            shape = RoundedCornerShape(12.dp),
        ) {
            Text("Copy")
        }
        Button(
            onClick = onTest,
            shape = RoundedCornerShape(12.dp),
        ) {
            Text("Run")
        }
    }
}
