package com.balajitechlabs.btllink.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.absoluteValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.balajitechlabs.btllink.R
import com.balajitechlabs.btllink.data.UrlShortener
import com.balajitechlabs.btllink.ui.components.AboutMeFooter
import com.balajitechlabs.btllink.ui.components.AboutMeSheet
import com.balajitechlabs.btllink.ui.components.AboutSection
import com.balajitechlabs.btllink.ui.components.AppUpdateSection
import com.balajitechlabs.btllink.ui.components.DeveloperOptionsSheet
import com.balajitechlabs.btllink.ui.components.EssentialsConnectionRow
import com.balajitechlabs.btllink.ui.components.ExpandableOptionalSection
import com.balajitechlabs.btllink.ui.components.ExpirationChipRow
import com.balajitechlabs.btllink.ui.components.FloatingNavItem
import com.balajitechlabs.btllink.ui.components.FloatingPillNavBar
import com.balajitechlabs.btllink.ui.components.HeroDotWaveBackdrop
import com.balajitechlabs.btllink.ui.components.IconToggleItem
import com.balajitechlabs.btllink.ui.components.PermissionManagerSection
import com.balajitechlabs.btllink.ui.components.QrCodeSheet
import com.balajitechlabs.btllink.ui.components.RoundedCardContainer
import com.balajitechlabs.btllink.ui.components.SegmentedPicker
import com.balajitechlabs.btllink.ui.components.SettingsSectionHeader
import com.balajitechlabs.btllink.ui.components.ShortLinkHistorySection
import com.balajitechlabs.btllink.ui.components.ShortenErrorBanner
import com.balajitechlabs.btllink.ui.components.ShortenPrimaryButton
import com.balajitechlabs.btllink.ui.components.ShortenedResultCard
import com.balajitechlabs.btllink.ui.components.UpdateReleaseDialog
import com.balajitechlabs.btllink.ui.components.progressiveEdgeFade
import com.balajitechlabs.btllink.util.AppUpdater
import com.balajitechlabs.btllink.util.HapticUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ShortenerStudioScreen(
    initialTab: Int = 0,
    initialUrl: String = "",
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = initialTab.coerceIn(0, 2),
        pageCount = { 3 },
    )
    val selectedTab = pagerState.currentPage
    var resumeRefreshKey by remember { mutableIntStateOf(0) }
    var availableUpdateBanner by remember { mutableStateOf<AppUpdater.UpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showAboutMeSheet by remember { mutableStateOf(false) }
    var showDevOptionsSheet by remember { mutableStateOf(false) }
    var logoSpinTarget by remember { mutableStateOf(0f) }
    var logoPressed by remember { mutableStateOf(false) }
    val logoRotation by animateFloatAsState(
        targetValue = logoSpinTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "logoRotation",
    )
    val logoScale by animateFloatAsState(
        targetValue = if (logoPressed) 0.9f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "logoScale",
    )

    var urlInput by remember { mutableStateOf(initialUrl) }
    var selectedExpiration by remember { mutableStateOf(UrlShortener.getDefaultExpiration(context)) }
    var customAliasInput by remember { mutableStateOf("") }
    var isAliasExpanded by remember { mutableStateOf(false) }
    var aliasAvailability by remember { mutableStateOf(UrlShortener.AliasAvailability.EMPTY) }
    var passcodeInput by remember { mutableStateOf("") }
    var showPasscode by remember { mutableStateOf(false) }
    var isPasscodeExpanded by remember { mutableStateOf(false) }
    var stripTrackingEnabled by remember { mutableStateOf(UrlShortener.isAutoStripTrackingEnabled(context)) }
    var isShortening by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var shortenedUrlResult by remember { mutableStateOf<String?>(null) }

    var historyList by remember { mutableStateOf(UrlShortener.getHistory(context)) }
    var currentTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var qrContentUri by remember { mutableStateOf<String?>(null) }

    var defaultExpiration by remember { mutableStateOf(UrlShortener.getDefaultExpiration(context)) }
    var autoCopySetting by remember { mutableStateOf(UrlShortener.isAutoCopyEnabled(context)) }
    var autoStripSetting by remember { mutableStateOf(UrlShortener.isAutoStripTrackingEnabled(context)) }
    var notificationSetting by remember { mutableStateOf(UrlShortener.isNotificationEnabled(context)) }
    var shareSheetHistory by remember { mutableStateOf(UrlShortener.isShowHistoryInShareSheetEnabled(context)) }
    var shareSheetSimple by remember { mutableStateOf(UrlShortener.isShareSheetSimpleModeEnabled(context)) }
    var themeMode by remember { mutableStateOf(UrlShortener.getThemeMode(context)) }
    var monochromeEnabled by remember { mutableStateOf(UrlShortener.isMonochromeEnabled(context)) }
    var dynamicColorEnabled by remember { mutableStateOf(UrlShortener.isDynamicColorEnabled(context)) }
    var pitchBlackEnabled by remember { mutableStateOf(UrlShortener.isPitchBlackEnabled(context)) }

    fun syncStateFromStore() {
        historyList = UrlShortener.getHistory(context)
        defaultExpiration = UrlShortener.getDefaultExpiration(context)
        autoCopySetting = UrlShortener.isAutoCopyEnabled(context)
        autoStripSetting = UrlShortener.isAutoStripTrackingEnabled(context)
        stripTrackingEnabled = autoStripSetting
        notificationSetting = UrlShortener.isNotificationEnabled(context)
        shareSheetHistory = UrlShortener.isShowHistoryInShareSheetEnabled(context)
        shareSheetSimple = UrlShortener.isShareSheetSimpleModeEnabled(context)
        themeMode = UrlShortener.getThemeMode(context)
        monochromeEnabled = UrlShortener.isMonochromeEnabled(context)
        dynamicColorEnabled = UrlShortener.isDynamicColorEnabled(context)
        pitchBlackEnabled = UrlShortener.isPitchBlackEnabled(context)
    }

    val submitShorten: () -> Unit = submit@{
        if (isShortening) return@submit
        if (urlInput.isBlank()) {
            errorMessage = resources.getString(R.string.shorten_error_invalid_url)
            return@submit
        }
        if (aliasAvailability == UrlShortener.AliasAvailability.INVALID) {
            errorMessage = resources.getString(R.string.shorten_error_invalid_alias)
            return@submit
        }
        if (aliasAvailability == UrlShortener.AliasAvailability.TAKEN) {
            errorMessage = resources.getString(R.string.shorten_error_slug_conflict)
            return@submit
        }
        if (aliasAvailability == UrlShortener.AliasAvailability.RESERVED) {
            errorMessage = resources.getString(R.string.shorten_error_reserved_alias)
            return@submit
        }
        isShortening = true
        errorMessage = null
        shortenedUrlResult = null
        scope.launch {
            try {
                val result = UrlShortener.shortenUrl(
                    url = urlInput,
                    expiration = selectedExpiration,
                    customSlug = customAliasInput,
                    passcode = passcodeInput,
                    stripTrackingOverride = stripTrackingEnabled,
                    context = context,
                    autoCopyOnSuccess = true,
                )
                shortenedUrlResult = result
                urlInput = ""
                customAliasInput = ""
                passcodeInput = ""
                isAliasExpanded = false
                isPasscodeExpanded = false
                historyList = UrlShortener.getHistory(context)
                if (UrlShortener.isAutoCopyEnabled(context)) {
                    Toast.makeText(
                        context,
                        resources.getString(R.string.action_copy_clipboard),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            } catch (e: Exception) {
                errorMessage = resources.getString(UrlShortener.mapErrorStringRes(e))
            } finally {
                isShortening = false
            }
        }
    }

    DisposableEffect(context) {
        val listener = UrlShortener.registerHistoryListener(context) {
            syncStateFromStore()
        }
        onDispose {
            UrlShortener.unregisterHistoryListener(context, listener)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeRefreshKey++
                syncStateFromStore()
                scope.launch {
                    if (UrlShortener.refreshHistoryStatuses(context)) {
                        historyList = UrlShortener.getHistory(context)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (UrlShortener.refreshHistoryStatuses(context)) {
            historyList = UrlShortener.getHistory(context)
        }
        // Auto-check GitHub for new releases on app launch
        when (val check = AppUpdater.checkForUpdates()) {
            is AppUpdater.CheckResult.UpdateAvailable -> {
                availableUpdateBanner = check.info
            }
            else -> Unit
        }
        while (true) {
            delay(1_000)
            currentTimeMs = System.currentTimeMillis()
        }
    }

    LaunchedEffect(historyList, selectedTab) {
        val hasActive = historyList.any { !it.isExpired(System.currentTimeMillis()) }
        if ((selectedTab == 1 || shortenedUrlResult != null) && hasActive) {
            if (UrlShortener.refreshHistoryStatuses(context)) {
                historyList = UrlShortener.getHistory(context)
            }
            while (true) {
                delay(4_000)
                if (UrlShortener.refreshHistoryStatuses(context)) {
                    historyList = UrlShortener.getHistory(context)
                }
            }
        }
    }

    LaunchedEffect(customAliasInput) {
        val trimmed = customAliasInput.trim()
        if (trimmed.isEmpty()) {
            aliasAvailability = UrlShortener.AliasAvailability.EMPTY
            return@LaunchedEffect
        }
        if (!UrlShortener.isValidAliasFormat(trimmed)) {
            aliasAvailability = UrlShortener.AliasAvailability.INVALID
            return@LaunchedEffect
        }
        aliasAvailability = UrlShortener.AliasAvailability.CHECKING
        delay(350)
        aliasAvailability = UrlShortener.checkAliasAvailability(trimmed, context = context)
    }

    val resultExpired = shortenedUrlResult?.let { url ->
        historyList.find { it.shortUrl == url }?.isExpired(currentTimeMs) ?: false
    } ?: false

    val activeCount = historyList.count { !it.isExpired(currentTimeMs) }
    val expiredCount = historyList.size - activeCount

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            HeroDotWaveBackdrop(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .align(Alignment.TopCenter),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Structured hero header with extra breathing room for animated logo / cover transition
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .size(46.dp)
                                .graphicsLayer {
                                    rotationZ = logoRotation
                                    scaleX = logoScale
                                    scaleY = logoScale
                                }
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    logoSpinTarget += 360f
                                    scope.launch {
                                        logoPressed = true
                                        delay(120)
                                        logoPressed = false
                                    }
                                },
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.btl_link_logo),
                                contentDescription = stringResource(R.string.app_name),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(9.dp),
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.shorten_plugin_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = if (activeCount > 0) "$activeCount active" else "btl.dpdns.org",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                AnimatedVisibility(
                    visible = availableUpdateBanner != null,
                    enter = fadeIn() + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    availableUpdateBanner?.let { update ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    showUpdateDialog = true
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.rounded_download_24),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(7.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.update_available_title, update.versionName),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = "Tap to view notes & install",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                ) {
                                    Text(
                                        text = "Install",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .progressiveEdgeFade(
                        fadeColor = MaterialTheme.colorScheme.surfaceContainer,
                        topHeight = 12.dp,
                        bottomHeight = 56.dp,
                    ),
                beyondViewportPageCount = 1,
            ) { page ->
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = 1f - (0.04f * pageOffset.coerceIn(0f, 1f))
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - (0.35f * pageOffset.coerceIn(0f, 1f))
                        }
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    when (page) {
                0 -> {
                    // Quick Actions strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceBright,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                                    if (!clipText.isNullOrBlank()) {
                                        urlInput = clipText
                                        errorMessage = null
                                    } else {
                                        Toast.makeText(
                                            context,
                                            resources.getString(R.string.shorten_qs_no_url_clipboard),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_content_paste_24),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Paste",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceBright,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    scope.launch { pagerState.animateScrollToPage(1) }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_history_24),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "$activeCount Saved",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceBright,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    scope.launch { pagerState.animateScrollToPage(2) }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_bolt_24),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = defaultExpiration.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.extraSmall)
                                .background(MaterialTheme.colorScheme.surfaceBright)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = {
                                    urlInput = it
                                    errorMessage = null
                                },
                                label = { Text(stringResource(R.string.shorten_target_url_label)) },
                                placeholder = { Text(stringResource(R.string.shorten_target_url_hint)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Go,
                                ),
                                keyboardActions = KeyboardActions(onGo = { submitShorten() }),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (urlInput.isNotEmpty()) {
                                            IconButton(
                                                onClick = {
                                                    HapticUtil.performVirtualKeyHaptic(view)
                                                    urlInput = ""
                                                    errorMessage = null
                                                },
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.rounded_cancel_24),
                                                    contentDescription = stringResource(R.string.shorten_clear_url),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                HapticUtil.performVirtualKeyHaptic(view)
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                                                if (!clipText.isNullOrBlank()) {
                                                    urlInput = clipText
                                                    errorMessage = null
                                                }
                                            },
                                        ) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.rounded_content_paste_24),
                                                contentDescription = stringResource(R.string.shorten_paste_button),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                },
                            )

                            Text(
                                text = stringResource(R.string.shorten_expiry_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )

                            ExpirationChipRow(
                                selected = selectedExpiration,
                                onSelect = { selectedExpiration = it },
                            )
                        }

                        ExpandableOptionalSection(
                            titleRes = R.string.shorten_custom_alias_label,
                            isExpanded = isAliasExpanded,
                            onToggle = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                isAliasExpanded = !isAliasExpanded
                            },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = customAliasInput,
                                    onValueChange = {
                                        customAliasInput = it
                                        errorMessage = null
                                    },
                                    placeholder = { Text(stringResource(R.string.shorten_custom_alias_hint)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    isError = aliasAvailability == UrlShortener.AliasAvailability.INVALID ||
                                        aliasAvailability == UrlShortener.AliasAvailability.TAKEN ||
                                        aliasAvailability == UrlShortener.AliasAvailability.RESERVED,
                                )

                                val statusText = when (aliasAvailability) {
                                    UrlShortener.AliasAvailability.EMPTY -> null
                                    UrlShortener.AliasAvailability.INVALID -> stringResource(R.string.shorten_error_invalid_alias)
                                    UrlShortener.AliasAvailability.CHECKING -> stringResource(R.string.shorten_alias_checking)
                                    UrlShortener.AliasAvailability.AVAILABLE -> stringResource(R.string.shorten_alias_available)
                                    UrlShortener.AliasAvailability.TAKEN -> stringResource(R.string.shorten_alias_taken)
                                    UrlShortener.AliasAvailability.RESERVED -> stringResource(R.string.shorten_alias_reserved)
                                    UrlShortener.AliasAvailability.ERROR -> null
                                }
                                statusText?.let { text ->
                                    val color = when (aliasAvailability) {
                                        UrlShortener.AliasAvailability.AVAILABLE -> MaterialTheme.colorScheme.primary
                                        UrlShortener.AliasAvailability.CHECKING -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> MaterialTheme.colorScheme.error
                                    }
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = color,
                                    )
                                }
                            }
                        }

                        ExpandableOptionalSection(
                            titleRes = R.string.shorten_passcode_label,
                            isExpanded = isPasscodeExpanded,
                            onToggle = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                isPasscodeExpanded = !isPasscodeExpanded
                            },
                        ) {
                            OutlinedTextField(
                                value = passcodeInput,
                                onValueChange = { passcodeInput = it },
                                placeholder = { Text(stringResource(R.string.shorten_passcode_hint)) },
                                singleLine = true,
                                visualTransformation = if (showPasscode) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            HapticUtil.performVirtualKeyHaptic(view)
                                            showPasscode = !showPasscode
                                        },
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.rounded_visibility_24),
                                            contentDescription = stringResource(R.string.shorten_toggle_passcode_visibility),
                                            tint = if (showPasscode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            )
                        }

                        IconToggleItem(
                            iconRes = R.drawable.rounded_shield_24,
                            title = stringResource(R.string.shorten_strip_tracking),
                            description = stringResource(R.string.shorten_settings_auto_strip_desc),
                            isChecked = stripTrackingEnabled,
                            onCheckedChange = { stripTrackingEnabled = it },
                        )
                    }

                    ShortenPrimaryButton(
                        isLoading = isShortening,
                        onClick = submitShorten,
                    )

                    AnimatedVisibility(
                        visible = errorMessage != null,
                        enter = fadeIn() + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        ShortenErrorBanner(errorMessage = errorMessage)
                    }

                    AnimatedVisibility(
                        visible = shortenedUrlResult != null,
                        enter = fadeIn() + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        ShortenedResultCard(
                            shortUrl = shortenedUrlResult,
                            onQrClick = { qrContentUri = it },
                            isExpired = resultExpired,
                        )
                    }
                }

                1 -> {
                    // Dashboard Stats Row (Essentials style)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val stats = listOf(
                            Triple("Total", historyList.size.toString(), MaterialTheme.colorScheme.primary),
                            Triple("Active", activeCount.toString(), MaterialTheme.colorScheme.tertiary),
                            Triple("Expired", expiredCount.toString(), MaterialTheme.colorScheme.error),
                        )
                        stats.forEach { (label, value, color) ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceBright,
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = color,
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    ShortLinkHistorySection(
                        historyList = historyList,
                        currentTimeMs = currentTimeMs,
                        onHistoryChanged = { historyList = UrlShortener.getHistory(context) },
                        onQrClick = { qrContentUri = it },
                    )
                }

                2 -> {
                    AppUpdateSection(
                        onUpdateFound = { info ->
                            availableUpdateBanner = info
                        },
                    )

                    SettingsSectionHeader(
                        iconRes = R.drawable.rounded_settings_24,
                        title = stringResource(R.string.shorten_settings_section_general),
                    )

                    RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.extraSmall)
                                .background(MaterialTheme.colorScheme.surfaceBright)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.shorten_settings_default_expiry_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.shorten_settings_default_expiry_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ExpirationChipRow(
                                selected = defaultExpiration,
                                onSelect = { exp ->
                                    defaultExpiration = exp
                                    selectedExpiration = exp
                                    UrlShortener.setDefaultExpiration(context, exp)
                                },
                            )
                        }

                        IconToggleItem(
                            iconRes = R.drawable.rounded_content_copy_24,
                            title = stringResource(R.string.shorten_settings_auto_copy_title),
                            description = stringResource(R.string.shorten_settings_auto_copy_desc),
                            isChecked = autoCopySetting,
                            onCheckedChange = {
                                autoCopySetting = it
                                UrlShortener.setAutoCopyEnabled(context, it)
                            },
                        )

                        IconToggleItem(
                            iconRes = R.drawable.rounded_shield_24,
                            title = stringResource(R.string.shorten_settings_auto_strip_title),
                            description = stringResource(R.string.shorten_settings_auto_strip_desc),
                            isChecked = autoStripSetting,
                            onCheckedChange = {
                                autoStripSetting = it
                                stripTrackingEnabled = it
                                UrlShortener.setAutoStripTrackingEnabled(context, it)
                            },
                        )

                        IconToggleItem(
                            iconRes = R.drawable.rounded_notification_settings_24,
                            title = stringResource(R.string.shorten_settings_notification_title),
                            description = stringResource(R.string.shorten_settings_notification_desc),
                            isChecked = notificationSetting,
                            onCheckedChange = {
                                notificationSetting = it
                                UrlShortener.setNotificationEnabled(context, it)
                            },
                        )
                    }

                    SettingsSectionHeader(
                        iconRes = R.drawable.rounded_visibility_24,
                        title = stringResource(R.string.settings_section_appearance),
                    )

                    RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                        val themeLabels = mapOf(
                            UrlShortener.ThemeMode.SYSTEM to stringResource(R.string.theme_mode_system),
                            UrlShortener.ThemeMode.LIGHT to stringResource(R.string.theme_mode_light),
                            UrlShortener.ThemeMode.DARK to stringResource(R.string.theme_mode_dark),
                        )
                        SegmentedPicker(
                            items = UrlShortener.ThemeMode.entries,
                            selectedItem = themeMode,
                            onItemSelected = { mode ->
                                themeMode = mode
                                UrlShortener.setThemeMode(context, mode)
                            },
                            labelProvider = { themeLabels[it] ?: it.key },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        IconToggleItem(
                            iconRes = R.drawable.rounded_shield_24,
                            title = stringResource(R.string.settings_monochrome_title),
                            description = stringResource(R.string.settings_monochrome_desc),
                            isChecked = monochromeEnabled,
                            onCheckedChange = {
                                monochromeEnabled = it
                                UrlShortener.setMonochromeEnabled(context, it)
                            },
                        )

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            IconToggleItem(
                                iconRes = R.drawable.rounded_bolt_24,
                                title = stringResource(R.string.settings_dynamic_color_title),
                                description = stringResource(R.string.settings_dynamic_color_desc),
                                isChecked = dynamicColorEnabled,
                                enabled = !monochromeEnabled,
                                onCheckedChange = {
                                    dynamicColorEnabled = it
                                    UrlShortener.setDynamicColorEnabled(context, it)
                                },
                            )
                        }

                        IconToggleItem(
                            iconRes = R.drawable.rounded_visibility_24,
                            title = stringResource(R.string.settings_pitch_black_title),
                            description = stringResource(R.string.settings_pitch_black_desc),
                            isChecked = pitchBlackEnabled,
                            onCheckedChange = {
                                pitchBlackEnabled = it
                                UrlShortener.setPitchBlackEnabled(context, it)
                            },
                        )
                    }

                    SettingsSectionHeader(
                        iconRes = R.drawable.rounded_share_24,
                        title = stringResource(R.string.shorten_settings_section_share_sheet),
                    )

                    RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                        EssentialsConnectionRow(refreshKey = resumeRefreshKey)

                        IconToggleItem(
                            iconRes = R.drawable.rounded_history_24,
                            title = stringResource(R.string.shorten_settings_share_sheet_history_title),
                            description = stringResource(R.string.shorten_settings_share_sheet_history_desc),
                            isChecked = shareSheetHistory,
                            onCheckedChange = {
                                shareSheetHistory = it
                                UrlShortener.setShowHistoryInShareSheetEnabled(context, it)
                            },
                        )

                        IconToggleItem(
                            iconRes = R.drawable.rounded_bolt_24,
                            title = stringResource(R.string.shorten_settings_share_sheet_simple_title),
                            description = stringResource(R.string.shorten_settings_share_sheet_simple_desc),
                            isChecked = shareSheetSimple,
                            onCheckedChange = {
                                shareSheetSimple = it
                                UrlShortener.setShareSheetSimpleModeEnabled(context, it)
                            },
                        )
                    }

                    PermissionManagerSection(refreshKey = resumeRefreshKey)

                    AboutSection()

                    AboutMeFooter(
                        onOpenAboutMe = { showAboutMeSheet = true },
                        onOpenDeveloperOptions = { showDevOptionsSheet = true },
                    )
                }
            }

            Spacer(modifier = Modifier.height(108.dp))
                }
            }
        }
        }
    }

    FloatingPillNavBar(
        items = listOf(
            FloatingNavItem(
                index = 0,
                labelRes = R.string.shorten_tab_create,
                iconRes = R.drawable.rounded_link_24,
            ),
            FloatingNavItem(
                index = 1,
                labelRes = R.string.shorten_tab_history,
                iconRes = R.drawable.rounded_history_24,
                badgeCount = activeCount,
            ),
            FloatingNavItem(
                index = 2,
                labelRes = R.string.shorten_tab_settings,
                iconRes = R.drawable.rounded_settings_24,
                showDot = availableUpdateBanner != null,
            ),
        ),
        selectedIndex = selectedTab,
        onItemSelected = { target ->
            scope.launch { pagerState.animateScrollToPage(target) }
        },
        modifier = Modifier.align(Alignment.BottomCenter),
    )
    }

    if (showUpdateDialog) {
        availableUpdateBanner?.let { info ->
            UpdateReleaseDialog(
                info = info,
                onDismiss = { showUpdateDialog = false },
            )
        }
    }

    if (showAboutMeSheet) {
        AboutMeSheet(
            onDismiss = { showAboutMeSheet = false },
        )
    }

    if (showDevOptionsSheet) {
        DeveloperOptionsSheet(
            onDismiss = { showDevOptionsSheet = false },
        )
    }

    qrContentUri?.let { qrUri ->
        QrCodeSheet(
            contentUri = qrUri,
            onDismiss = { qrContentUri = null },
        )
    }
}
