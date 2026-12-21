package com.balajitechlabs.btllink.ui.screens

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.balajitechlabs.btllink.R
import com.balajitechlabs.btllink.tile.ShortenerTileService
import com.balajitechlabs.btllink.ui.components.EssentialsConnectionRow
import com.balajitechlabs.btllink.ui.components.HeroDotWaveBackdrop
import com.balajitechlabs.btllink.ui.components.RoundedCardContainer
import com.balajitechlabs.btllink.util.AppUpdater
import com.balajitechlabs.btllink.util.HapticUtil
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })

    var resumeRefreshKey by remember { mutableIntStateOf(0) }
    var notifGranted by remember(resumeRefreshKey) {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            },
        )
    }
    var installGranted by remember(resumeRefreshKey) {
        mutableStateOf(AppUpdater.canInstallUnknownApps(context))
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notifGranted = granted || NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeRefreshKey++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val floatAnim = rememberInfiniteTransition(label = "onboardingFloat")
    val logoFloat by floatAnim.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "logoFloatY",
    )
    val logoSpin by floatAnim.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "onboardingLogoSpin",
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = scheme.surfaceContainer,
        contentColor = scheme.onSurface,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        HeroDotWaveBackdrop(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.TopCenter),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar with subtle Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${pagerState.currentPage + 1} / 4",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp),
                )
                if (pagerState.currentPage < 3) {
                    TextButton(
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            onFinished()
                        },
                    ) {
                        Text(stringResource(R.string.onboarding_skip))
                    }
                } else {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                val tileLabel = stringResource(R.string.tile_url_shortener)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                            val scale = 1f - (0.06f * pageOffset.coerceIn(0f, 1f))
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - (0.5f * pageOffset.coerceIn(0f, 1f))
                        }
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when (page) {
                        // 1. Welcome
                        0 -> {
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .graphicsLayer { translationY = logoFloat },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.btl_logo_outer),
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationZ = logoSpin },
                                )
                                Icon(
                                    painter = painterResource(id = R.drawable.btl_logo_b),
                                    contentDescription = stringResource(R.string.app_name),
                                    tint = scheme.primary,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                text = stringResource(R.string.onboarding_welcome_title),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.onboarding_welcome_desc),
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf("Auto-Expiring", "Zero Trackers", "FOSS").forEach { tag ->
                                    Surface(
                                        shape = CircleShape,
                                        color = scheme.surfaceBright,
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = scheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Privacy & Terms
                        1 -> {
                            Surface(
                                shape = CircleShape,
                                color = scheme.primary,
                                modifier = Modifier.size(64.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_shield_24),
                                    contentDescription = null,
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = stringResource(R.string.onboarding_privacy_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.onboarding_privacy_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                                OnboardingInfoRow(
                                    iconRes = R.drawable.rounded_shield_24,
                                    title = "Zero trackers",
                                    subtitle = "No analytics, no ads, no accounts",
                                )
                                OnboardingInfoRow(
                                    iconRes = R.drawable.rounded_history_24,
                                    title = "Auto-expiring links",
                                    subtitle = "Removed from btl.dpdns.org when expired",
                                )
                                OnboardingInfoRow(
                                    iconRes = R.drawable.rounded_content_copy_24,
                                    title = "Local history",
                                    subtitle = "Up to 200 links stored only on your device",
                                )
                                OnboardingInfoRow(
                                    iconRes = R.drawable.rounded_link_24,
                                    title = "Open source (MIT)",
                                    subtitle = "github.com/balajitechlabs/btl-link-app",
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, AppUpdater.GITHUB_REPO_URL.toUri())
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }
                                    },
                                )
                            }
                        }

                        // 3. Permissions (optional)
                        2 -> {
                            Surface(
                                shape = CircleShape,
                                color = scheme.primary,
                                modifier = Modifier.size(64.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_notification_settings_24),
                                    contentDescription = null,
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = stringResource(R.string.onboarding_permissions_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.onboarding_permissions_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                                OnboardingPermRow(
                                    iconRes = R.drawable.rounded_notification_settings_24,
                                    title = stringResource(R.string.perm_notifications_title),
                                    subtitle = stringResource(R.string.perm_notifications_desc),
                                    granted = notifGranted,
                                    onClick = {
                                        HapticUtil.performVirtualKeyHaptic(view)
                                        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                                )
                                            }
                                        }
                                    },
                                )
                                OnboardingPermRow(
                                    iconRes = R.drawable.rounded_download_24,
                                    title = stringResource(R.string.perm_install_unknown_title),
                                    subtitle = stringResource(R.string.perm_install_unknown_desc),
                                    granted = installGranted,
                                    onClick = {
                                        HapticUtil.performVirtualKeyHaptic(view)
                                        AppUpdater.openInstallUnknownAppsSettings(context)
                                    },
                                )
                            }
                        }

                        // 4. Ready & Essentials
                        3 -> {
                            Surface(
                                shape = CircleShape,
                                color = scheme.primary,
                                modifier = Modifier.size(64.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_check_24),
                                    contentDescription = null,
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = stringResource(R.string.onboarding_ready_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.onboarding_ready_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                                EssentialsConnectionRow(refreshKey = resumeRefreshKey)
                                OnboardingInfoRow(
                                    iconRes = R.drawable.rounded_bolt_24,
                                    title = "Quick Settings Tile",
                                    subtitle = "Tap to add “Shorten URL” tile",
                                    onClick = {
                                        HapticUtil.performVirtualKeyHaptic(view)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            val sbm = context.getSystemService(StatusBarManager::class.java)
                                            sbm?.requestAddTileService(
                                                ComponentName(context, ShortenerTileService::class.java),
                                                tileLabel,
                                                Icon.createWithResource(context, R.drawable.rounded_link_24),
                                                ContextCompat.getMainExecutor(context),
                                            ) { result ->
                                                val msg = when (result) {
                                                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Tile added to Quick Settings"
                                                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Tile is already added"
                                                    else -> null
                                                }
                                                if (msg != null) {
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Pull down Quick Settings and add “Shorten URL”",
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Animated dot indicator
            Row(
                modifier = Modifier
                    .padding(vertical = 16.dp)
                    .animateContentSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(4) { idx ->
                    val selected = pagerState.currentPage == idx
                    val width by animateDpAsState(
                        targetValue = if (selected) 24.dp else 8.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "dotWidth_$idx",
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(if (selected) scheme.primary else scheme.outlineVariant),
                    )
                }
            }

            // Single bottom action button
            val buttonLabel = when (pagerState.currentPage) {
                0 -> R.string.onboarding_next
                1 -> R.string.onboarding_agree
                2 -> R.string.onboarding_next
                else -> R.string.onboarding_get_started
            }
            Button(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    if (pagerState.currentPage < 3) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onFinished()
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Text(
                    text = stringResource(buttonLabel),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
        }
    }
}

@Composable
private fun OnboardingInfoRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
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
private fun OnboardingPermRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    granted: Boolean,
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
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (granted) {
            FilledTonalButton(
                onClick = onClick,
                shape = CircleShape,
            ) {
                Text(
                    text = stringResource(R.string.perm_status_granted),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        } else {
            Button(
                onClick = onClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = stringResource(R.string.perm_action_grant),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
