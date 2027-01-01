package com.balajitechlabs.btllink.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontFamily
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
import com.balajitechlabs.btllink.ui.components.DomainPickerList
import com.balajitechlabs.btllink.ui.components.DomainPickerSheet
import com.balajitechlabs.btllink.ui.components.EssentialsConnectionRow
import com.balajitechlabs.btllink.ui.components.ExpandableOptionalSection
import com.balajitechlabs.btllink.ui.components.ExpirationChipRow
import com.balajitechlabs.btllink.ui.components.FloatingNavItem
import com.balajitechlabs.btllink.ui.components.FloatingPillNavBar
import com.balajitechlabs.btllink.ui.components.HeroDotWaveBackdrop
import com.balajitechlabs.btllink.ui.components.IconToggleItem
import com.balajitechlabs.btllink.ui.components.PermissionManagerSection
import com.balajitechlabs.btllink.ui.components.PrivacyPolicySheet
import com.balajitechlabs.btllink.ui.components.ThirdPartyNoticeSheet
import com.balajitechlabs.btllink.ui.components.QrCodeSheet
import com.balajitechlabs.btllink.ui.components.RoundedCardContainer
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
    LaunchedEffect(initialTab) {
        val target = initialTab.coerceIn(0, 2)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }
    val selectedTab = pagerState.currentPage
    var resumeRefreshKey by remember { mutableIntStateOf(0) }
    var availableUpdateBanner by remember { mutableStateOf<AppUpdater.UpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showAboutMeSheet by remember { mutableStateOf(false) }
    var showDevOptionsSheet by remember { mutableStateOf(false) }
    var showDomainPickerSheet by remember { mutableStateOf(false) }
    var showPrivacyPolicySheet by remember { mutableStateOf(false) }
    var showThirdPartyNoticeSheet by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val overscrollThresholdPx = with(density) { 40.dp.toPx() }
    val settingsOverscrollPull = remember { Animatable(0f) }
    val settingsOverscrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f) {
                    scope.launch {
                        val next = (settingsOverscrollPull.value + available.y)
                            .coerceIn(-overscrollThresholdPx * 1.6f, 0f)
                        settingsOverscrollPull.snapTo(next)
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (settingsOverscrollPull.value <= -overscrollThresholdPx) {
                    HapticUtil.performVirtualKeyHaptic(view)
                    showAboutMeSheet = true
                }
                settingsOverscrollPull.animateTo(
                    0f,
                    spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
                return Velocity.Zero
            }
        }
    }
    var logoSpinTarget by remember { mutableFloatStateOf(0f) }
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
    val heroLoop = rememberInfiniteTransition(label = "heroLogoLoop")
    val idleRotation by heroLoop.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "idleLogoRotation",
    )
    val logoBreath by heroLoop.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "logoBreath",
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

    var selectedDomain by remember { mutableStateOf(UrlShortener.getCustomDomain(context)) }
    val isThirdParty = UrlShortener.isThirdPartyDomain(selectedDomain)
    var defaultExpiration by remember { mutableStateOf(UrlShortener.getDefaultExpiration(context)) }
    var autoCopySetting by remember { mutableStateOf(UrlShortener.isAutoCopyEnabled(context)) }
    var autoStripSetting by remember { mutableStateOf(UrlShortener.isAutoStripTrackingEnabled(context)) }
    var notificationSetting by remember { mutableStateOf(UrlShortener.isNotificationEnabled(context)) }
    var shareSheetHistory by remember { mutableStateOf(UrlShortener.isShowHistoryInShareSheetEnabled(context)) }
    var shareSheetSimple by remember { mutableStateOf(UrlShortener.isShareSheetSimpleModeEnabled(context)) }
    var shareSheetAutoClose by remember { mutableStateOf(UrlShortener.isShareSheetAutoCloseEnabled(context)) }
    var themeMode by remember { mutableStateOf(UrlShortener.getThemeMode(context)) }
    var monochromeEnabled by remember { mutableStateOf(UrlShortener.isMonochromeEnabled(context)) }
    var dynamicColorEnabled by remember { mutableStateOf(UrlShortener.isDynamicColorEnabled(context)) }
    var pitchBlackEnabled by remember { mutableStateOf(UrlShortener.isPitchBlackEnabled(context)) }

    fun syncStateFromStore() {
        historyList = UrlShortener.getHistory(context)
        selectedDomain = UrlShortener.getCustomDomain(context)
        defaultExpiration = UrlShortener.getDefaultExpiration(context)
        autoCopySetting = UrlShortener.isAutoCopyEnabled(context)
        autoStripSetting = UrlShortener.isAutoStripTrackingEnabled(context)
        stripTrackingEnabled = autoStripSetting
        notificationSetting = UrlShortener.isNotificationEnabled(context)
        shareSheetHistory = UrlShortener.isShowHistoryInShareSheetEnabled(context)
        shareSheetSimple = UrlShortener.isShareSheetSimpleModeEnabled(context)
        shareSheetAutoClose = UrlShortener.isShareSheetAutoCloseEnabled(context)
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
            errorMessage = resources.getString(
                if (isThirdParty) R.string.shorten_error_third_party_alias else R.string.shorten_error_invalid_alias,
            )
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
                    passcode = if (isThirdParty) null else passcodeInput,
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

    LaunchedEffect(customAliasInput, selectedDomain) {
        val trimmed = customAliasInput.trim()
        if (trimmed.isEmpty()) {
            aliasAvailability = UrlShortener.AliasAvailability.EMPTY
            return@LaunchedEffect
        }
        if (UrlShortener.isThirdPartyDomain(selectedDomain)) {
            aliasAvailability = if (UrlShortener.isValidThirdPartyAlias(trimmed)) {
                UrlShortener.AliasAvailability.EMPTY
            } else {
                UrlShortener.AliasAvailability.INVALID
            }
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
                    // Centered hero header with breathing room over the dot-wave backdrop
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .graphicsLayer {
                                    scaleX = logoScale * logoBreath
                                    scaleY = logoScale * logoBreath
                                }
                                .clip(CircleShape)
                                .clickable {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    logoSpinTarget += 360f
                                    scope.launch {
                                        logoPressed = true
                                        delay(120)
                                        logoPressed = false
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.btl_logo_outer),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { rotationZ = idleRotation + logoRotation },
                            )
                            Icon(
                                painter = painterResource(id = R.drawable.btl_logo_b),
                                contentDescription = stringResource(R.string.app_name),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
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
                val scrollModifier = if (page == 2) {
                    Modifier.nestedScroll(settingsOverscrollConnection)
                } else {
                    Modifier
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(scrollModifier)
                        .graphicsLayer {
                            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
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

                            val activeHost = UrlShortener.hostOf(selectedDomain) ?: selectedDomain
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        HapticUtil.performVirtualKeyHaptic(view)
                                        showDomainPickerSheet = true
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(
                                                if (isThirdParty) {
                                                    MaterialTheme.colorScheme.secondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                id = if (isThirdParty) R.drawable.rounded_link_24 else R.drawable.rounded_bolt_24,
                                            ),
                                            contentDescription = null,
                                            tint = if (isThirdParty) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            },
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "DOMAIN",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = activeHost,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isThirdParty) {
                                                    MaterialTheme.colorScheme.secondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.tertiaryContainer
                                                },
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        if (isThirdParty) R.string.shorten_third_party_badge else R.string.domain_badge_btl,
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (isThirdParty) {
                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onTertiaryContainer
                                                    },
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.domain_change_action),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = isThirdParty,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.rounded_shield_24),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "${stringResource(R.string.shorten_permanent)} • $activeHost",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            listOf("200/hr", "Alias OK", "No PIN", "No delete").forEach { tag ->
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.surfaceBright.copy(alpha = 0.8f),
                                                ) {
                                                    Text(
                                                        text = tag,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = stringResource(R.string.shorten_third_party_notice),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceBright,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    HapticUtil.performVirtualKeyHaptic(view)
                                                    showThirdPartyNoticeSheet = true
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.third_party_notice_button),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Icon(
                                                    painter = painterResource(id = R.drawable.rounded_open_in_browser_24),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = !isThirdParty,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            }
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
                                    UrlShortener.AliasAvailability.EMPTY -> if (isThirdParty) {
                                        stringResource(R.string.shorten_alias_third_party_note)
                                    } else {
                                        null
                                    }
                                    UrlShortener.AliasAvailability.INVALID -> stringResource(
                                        if (isThirdParty) R.string.shorten_error_third_party_alias else R.string.shorten_error_invalid_alias,
                                    )
                                    UrlShortener.AliasAvailability.CHECKING -> stringResource(R.string.shorten_alias_checking)
                                    UrlShortener.AliasAvailability.AVAILABLE -> stringResource(R.string.shorten_alias_available)
                                    UrlShortener.AliasAvailability.TAKEN -> stringResource(R.string.shorten_alias_taken)
                                    UrlShortener.AliasAvailability.RESERVED -> stringResource(R.string.shorten_alias_reserved)
                                    UrlShortener.AliasAvailability.ERROR -> null
                                }
                                statusText?.let { text ->
                                    val color = when (aliasAvailability) {
                                        UrlShortener.AliasAvailability.AVAILABLE -> MaterialTheme.colorScheme.primary
                                        UrlShortener.AliasAvailability.CHECKING,
                                        UrlShortener.AliasAvailability.EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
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

                        AnimatedVisibility(
                            visible = !isThirdParty,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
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
                                text = stringResource(R.string.shorten_settings_domain_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.shorten_settings_domain_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            DomainPickerList(
                                selectedDomain = selectedDomain,
                                onDomainSelected = { domain ->
                                    selectedDomain = domain
                                    UrlShortener.setCustomDomain(context, domain)
                                    if (UrlShortener.isThirdPartyDomain(domain)) {
                                        passcodeInput = ""
                                        isPasscodeExpanded = false
                                    }
                                },
                            )
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        HapticUtil.performVirtualKeyHaptic(view)
                                        showThirdPartyNoticeSheet = true
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.rounded_shield_24),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.third_party_notice_button),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        painter = painterResource(id = R.drawable.rounded_open_in_browser_24),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }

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

                        IconToggleItem(
                            iconRes = R.drawable.rounded_content_copy_24,
                            title = stringResource(R.string.shorten_settings_share_sheet_auto_close_title),
                            description = stringResource(R.string.shorten_settings_share_sheet_auto_close_desc),
                            isChecked = shareSheetAutoClose,
                            onCheckedChange = {
                                shareSheetAutoClose = it
                                UrlShortener.setShareSheetAutoCloseEnabled(context, it)
                            },
                        )
                    }

                    PermissionManagerSection(refreshKey = resumeRefreshKey)

                    AboutSection(
                        onOpenPrivacyPolicy = { showPrivacyPolicySheet = true },
                        onOpenThirdPartyNotice = { showThirdPartyNoticeSheet = true },
                    )

                    AboutMeFooter(
                        onOpenAboutMe = { showAboutMeSheet = true },
                        onOpenDeveloperOptions = { showDevOptionsSheet = true },
                        externalPullPx = settingsOverscrollPull.value,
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

    if (showDomainPickerSheet) {
        DomainPickerSheet(
            selectedDomain = selectedDomain,
            onDomainSelected = { domain ->
                selectedDomain = domain
                UrlShortener.setCustomDomain(context, domain)
                if (UrlShortener.isThirdPartyDomain(domain)) {
                    passcodeInput = ""
                    isPasscodeExpanded = false
                }
            },
            onOpenThirdPartyNotice = { showThirdPartyNoticeSheet = true },
            onDismiss = { showDomainPickerSheet = false },
        )
    }

    if (showPrivacyPolicySheet) {
        PrivacyPolicySheet(
            onOpenThirdPartyNotice = { showThirdPartyNoticeSheet = true },
            onDismiss = { showPrivacyPolicySheet = false },
        )
    }

    if (showThirdPartyNoticeSheet) {
        ThirdPartyNoticeSheet(
            onDismiss = { showThirdPartyNoticeSheet = false },
        )
    }

    qrContentUri?.let { qrUri ->
        QrCodeSheet(
            contentUri = qrUri,
            onDismiss = { qrContentUri = null },
        )
    }
}
