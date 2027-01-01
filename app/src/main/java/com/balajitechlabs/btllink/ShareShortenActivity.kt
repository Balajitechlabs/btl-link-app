package com.balajitechlabs.btllink

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.balajitechlabs.btllink.data.UrlShortener
import com.balajitechlabs.btllink.ui.components.BtlBottomSheet
import com.balajitechlabs.btllink.ui.components.ExpandableOptionalSection
import com.balajitechlabs.btllink.ui.components.ExpirationChipRow
import com.balajitechlabs.btllink.ui.components.IconToggleItem
import com.balajitechlabs.btllink.ui.components.QrCodeSheet
import com.balajitechlabs.btllink.ui.components.RoundedCardContainer
import com.balajitechlabs.btllink.ui.components.SegmentedPicker
import com.balajitechlabs.btllink.ui.components.ShortLinkHistorySection
import com.balajitechlabs.btllink.ui.components.ShortenErrorBanner
import com.balajitechlabs.btllink.ui.components.ShortenPrimaryButton
import com.balajitechlabs.btllink.ui.components.ShortenedResultCard
import com.balajitechlabs.btllink.ui.components.ThirdPartyNoticeSheet
import com.balajitechlabs.btllink.ui.theme.BtlLinkTheme
import com.balajitechlabs.btllink.util.HapticUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ShareShortenActivity : ComponentActivity() {
    companion object {
        const val ACTION_ESSENTIALS_SHORTEN_LINK = "com.sameerasw.essentials.action.SHORTEN_LINK"
        const val EXTRA_DIRECT_SHORTEN = "com.sameerasw.essentials.extra.DIRECT_SHORTEN"
        const val EXTRA_EXPIRATION = "com.sameerasw.essentials.extra.EXPIRATION"
        const val EXTRA_AUTO_COPY = "com.sameerasw.essentials.extra.AUTO_COPY"
        const val EXTRA_FROM_CLIPBOARD = "extra_from_clipboard"
        const val EXTRA_IS_TEST = "extra_is_test"
    }

    private data class IncomingRequest(
        val url: String,
        val clientAppHeader: String,
        val requestId: Int,
        val initialExpiration: UrlShortener.Expiration? = null,
        val autoCopyOverride: Boolean? = null,
    )

    private var requestCounter = 0
    private var incomingRequest by mutableStateOf<IncomingRequest?>(null)
    private var awaitingClipboardRead = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (!handleIncomingIntent(intent, isInitial = true)) {
            return
        }

        setContent {
            BtlLinkTheme {
                val req = incomingRequest
                if (req != null) {
                    StandaloneShareSheet(
                        targetUrl = req.url,
                        clientAppHeader = req.clientAppHeader,
                        requestId = req.requestId,
                        initialExpiration = req.initialExpiration,
                        autoCopyOverride = req.autoCopyOverride,
                        onDismiss = { finish() },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent, isInitial = false)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && awaitingClipboardRead) {
            awaitingClipboardRead = false
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
            val clipUrl = UrlShortener.extractFirstUrl(clipText)
            if (clipUrl == null) {
                Toast.makeText(this, getString(R.string.shorten_qs_no_url_clipboard), Toast.LENGTH_SHORT).show()
                if (incomingRequest == null) {
                    finish()
                }
                return
            }
            incomingRequest = IncomingRequest(
                url = clipUrl,
                clientAppHeader = "BTL-link-QS",
                requestId = ++requestCounter,
            )
        }
    }

    private fun handleIncomingIntent(intent: Intent, isInitial: Boolean): Boolean {
        if (intent.getBooleanExtra(EXTRA_FROM_CLIPBOARD, false)) {
            awaitingClipboardRead = true
            // Provide placeholder only on subsequent intents; wait for focus to read clipboard on Android 10+.
            return true
        }

        val isEssentialsIntent = intent.action == ACTION_ESSENTIALS_SHORTEN_LINK
        val isTestIntent = intent.getBooleanExtra(EXTRA_IS_TEST, false)
        if (isEssentialsIntent) {
            UrlShortener.recordEssentialsIntent(this, isTest = isTestIntent)
        }
        val rawText = when (intent.action) {
            ACTION_ESSENTIALS_SHORTEN_LINK -> intent.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            else -> intent.getStringExtra(Intent.EXTRA_TEXT)
        }
        val targetUrl = if (isEssentialsIntent) {
            UrlShortener.extractValidatedHttpUrl(rawText)
        } else {
            UrlShortener.extractFirstUrl(rawText)
        }

        if (targetUrl == null) {
            if (isEssentialsIntent && rawText.isNullOrBlank()) {
                startActivity(
                    Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            } else {
                Toast.makeText(this, getString(R.string.shorten_error_invalid_url), Toast.LENGTH_SHORT).show()
            }
            if (isInitial) {
                finish()
                return false
            }
            return true
        }

        val requestedExpiration = intent.getStringExtra(EXTRA_EXPIRATION)
            ?.trim()
            ?.lowercase()
            ?.let { key -> UrlShortener.Expiration.entries.find { it.key == key } }
        val autoCopyOverride = if (intent.hasExtra(EXTRA_AUTO_COPY)) {
            intent.getBooleanExtra(EXTRA_AUTO_COPY, true)
        } else {
            null
        }

        val directShorten = intent.getBooleanExtra(EXTRA_DIRECT_SHORTEN, false)
        if (directShorten) {
            val expiration = requestedExpiration ?: UrlShortener.getDefaultExpiration(this)
            val shouldCopy = autoCopyOverride ?: UrlShortener.isAutoCopyEnabled(this)
            lifecycleScope.launch {
                try {
                    UrlShortener.shortenUrl(
                        url = targetUrl,
                        expiration = expiration,
                        customSlug = null,
                        passcode = null,
                        stripTrackingOverride = null,
                        context = this@ShareShortenActivity,
                        clientAppHeader = if (isEssentialsIntent) "Essentials" else "BTL-link",
                        autoCopyOnSuccess = shouldCopy,
                    )
                    if (shouldCopy) {
                        Toast.makeText(
                            this@ShareShortenActivity,
                            getString(R.string.action_copy_clipboard),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(
                        this@ShareShortenActivity,
                        getString(UrlShortener.mapErrorStringRes(e)),
                        Toast.LENGTH_SHORT,
                    ).show()
                } finally {
                    finish()
                }
            }
            return false
        }

        incomingRequest = IncomingRequest(
            url = targetUrl,
            clientAppHeader = if (isEssentialsIntent) "Essentials" else "BTL-link",
            requestId = ++requestCounter,
            initialExpiration = requestedExpiration,
            autoCopyOverride = autoCopyOverride,
        )
        return true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StandaloneShareSheet(
    targetUrl: String,
    clientAppHeader: String,
    requestId: Int,
    initialExpiration: UrlShortener.Expiration? = null,
    autoCopyOverride: Boolean? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val isMinimalMode = remember { UrlShortener.isShareSheetSimpleModeEnabled(context) }
    val showHistoryTab = remember { UrlShortener.isShowHistoryInShareSheetEnabled(context) }
    val autoCloseAfterCopy = remember { UrlShortener.isShareSheetAutoCloseEnabled(context) }
    val defaultExpiration = remember { UrlShortener.getDefaultExpiration(context) }
    var activeDomain by remember { mutableStateOf(UrlShortener.getCustomDomain(context)) }
    val isThirdParty = UrlShortener.isThirdPartyDomain(activeDomain)

    var selectedTab by remember { mutableIntStateOf(0) }
    var urlInput by remember { mutableStateOf(targetUrl) }
    var selectedExpiration by remember { mutableStateOf(initialExpiration ?: defaultExpiration) }
    var customAliasInput by remember { mutableStateOf("") }
    var isAliasExpanded by remember { mutableStateOf(false) }
    var aliasAvailability by remember { mutableStateOf(UrlShortener.AliasAvailability.EMPTY) }
    var passcodeInput by remember { mutableStateOf("") }
    var showPasscode by remember { mutableStateOf(false) }
    var isPasscodeExpanded by remember { mutableStateOf(false) }
    var stripTrackingEnabled by remember { mutableStateOf(UrlShortener.isAutoStripTrackingEnabled(context)) }
    var isShortening by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var shortenedUrl by remember { mutableStateOf<String?>(null) }
    var historyList by remember { mutableStateOf(UrlShortener.getHistory(context)) }
    var currentTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var qrContentUri by remember { mutableStateOf<String?>(null) }
    var showThirdPartyNoticeSheet by remember { mutableStateOf(false) }
    var isThirdPartyDetailsExpanded by remember { mutableStateOf(false) }

    // Reset sheet state cleanly when a new intent arrives via onNewIntent
    LaunchedEffect(requestId) {
        urlInput = targetUrl
        activeDomain = UrlShortener.getCustomDomain(context)
        selectedExpiration = initialExpiration ?: defaultExpiration
        selectedTab = 0
        errorMessage = null
        shortenedUrl = null
        customAliasInput = ""
        passcodeInput = ""
        isAliasExpanded = false
        isPasscodeExpanded = false
    }

    val submitShorten: () -> Unit = submit@{
        if (isShortening) return@submit
        if (urlInput.isBlank()) {
            errorMessage = resources.getString(R.string.shorten_error_invalid_url)
            return@submit
        }
        if (!isMinimalMode) {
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
        }
        isShortening = true
        errorMessage = null
        scope.launch {
            try {
                val shouldCopy = autoCopyOverride ?: UrlShortener.isAutoCopyEnabled(context)
                val effectiveExpiration = if (isMinimalMode) {
                    initialExpiration ?: defaultExpiration
                } else {
                    selectedExpiration
                }
                val result = UrlShortener.shortenUrl(
                    url = urlInput,
                    expiration = effectiveExpiration,
                    customSlug = if (isMinimalMode) null else customAliasInput,
                    passcode = if (isMinimalMode || isThirdParty) null else passcodeInput,
                    stripTrackingOverride = if (isMinimalMode) null else stripTrackingEnabled,
                    context = context,
                    clientAppHeader = clientAppHeader,
                    autoCopyOnSuccess = shouldCopy,
                )
                shortenedUrl = result
                customAliasInput = ""
                passcodeInput = ""
                isAliasExpanded = false
                isPasscodeExpanded = false
                historyList = UrlShortener.getHistory(context)
                if (shouldCopy) {
                    val toastRes = if (UrlShortener.isThirdPartyDomain(result)) {
                        R.string.shorten_permanent_copied_toast
                    } else {
                        R.string.action_copy_clipboard
                    }
                    Toast.makeText(
                        context,
                        resources.getString(toastRes),
                        Toast.LENGTH_SHORT,
                    ).show()
                    if (autoCloseAfterCopy) {
                        onDismiss()
                    }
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
            historyList = UrlShortener.getHistory(context)
            activeDomain = UrlShortener.getCustomDomain(context)
            if (UrlShortener.isThirdPartyDomain(activeDomain)) {
                passcodeInput = ""
                isPasscodeExpanded = false
            }
        }
        onDispose { UrlShortener.unregisterHistoryListener(context, listener) }
    }

    LaunchedEffect(Unit) {
        if (UrlShortener.refreshHistoryStatuses(context)) {
            historyList = UrlShortener.getHistory(context)
        }
        while (true) {
            delay(1_000)
            currentTimeMs = System.currentTimeMillis()
        }
    }

    LaunchedEffect(historyList, selectedTab) {
        if ((selectedTab == 1 || shortenedUrl != null) && historyList.any { !it.isExpired(System.currentTimeMillis()) }) {
            while (true) {
                delay(4_000)
                if (UrlShortener.refreshHistoryStatuses(context)) {
                    historyList = UrlShortener.getHistory(context)
                }
            }
        }
    }

    LaunchedEffect(customAliasInput, activeDomain) {
        val trimmed = customAliasInput.trim()
        if (trimmed.isEmpty()) {
            aliasAvailability = UrlShortener.AliasAvailability.EMPTY
            return@LaunchedEffect
        }
        if (UrlShortener.isThirdPartyDomain(activeDomain)) {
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

    val resultExpired = shortenedUrl?.let { url ->
        historyList.find { it.shortUrl == url }?.isExpired(currentTimeMs) ?: false
    } ?: false

    BtlBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        scrollState = rememberScrollState(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showHistoryTab) {
                    RoundedCardContainer(modifier = Modifier.weight(1f)) {
                        SegmentedPicker(
                            items = listOf(0, 1),
                            selectedItem = selectedTab,
                            onItemSelected = {
                                selectedTab = it
                                HapticUtil.performVirtualKeyHaptic(view)
                            },
                            labelProvider = {
                                when (it) {
                                    0 -> resources.getString(R.string.shorten_tab_create)
                                    else -> "${resources.getString(R.string.shorten_tab_history)} (${historyList.size})"
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.shorten_url_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                }

                FilledIconButton(
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        context.startActivity(
                            Intent(context, MainActivity::class.java).apply {
                                putExtra(MainActivity.EXTRA_INITIAL_TAB, 2)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            },
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(64.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceBright,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_settings_24),
                        contentDescription = stringResource(R.string.shorten_tab_settings),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (selectedTab == 0 || !showHistoryTab) {
                RoundedCardContainer(
                    modifier = Modifier.fillMaxWidth(),
                    spacing = 2.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.surfaceBright)
                            .padding(14.dp),
                    ) {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { input ->
                                errorMessage = null
                                urlInput = input
                            },
                            singleLine = true,
                            label = { Text(stringResource(R.string.shorten_target_url_label)) },
                            placeholder = { Text(stringResource(R.string.shorten_target_url_hint)) },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go,
                            ),
                            keyboardActions = KeyboardActions(onGo = { submitShorten() }),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            trailingIcon = if (urlInput.isNotEmpty()) {
                                {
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
                            } else {
                                null
                            },
                        )
                    }

                    if (isMinimalMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.extraSmall)
                                .background(MaterialTheme.colorScheme.surfaceBright)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            val minimalDefaultLabel = if (isThirdParty) {
                                val host = UrlShortener.hostOf(activeDomain) ?: activeDomain
                                "${resources.getString(R.string.shorten_permanent)} • $host"
                            } else {
                                defaultExpiration.label
                            }
                            Text(
                                text = stringResource(R.string.shorten_share_sheet_using_defaults, minimalDefaultLabel),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.extraSmall)
                                .background(MaterialTheme.colorScheme.surfaceBright)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (isThirdParty) {
                                val activeHost = UrlShortener.hostOf(activeDomain) ?: activeDomain
                                val arrowRotation by animateFloatAsState(
                                    targetValue = if (isThirdPartyDetailsExpanded) 180f else 0f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "shareThirdPartyArrow",
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.extraSmall)
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                        .clickable {
                                            HapticUtil.performVirtualKeyHaptic(view)
                                            isThirdPartyDetailsExpanded = !isThirdPartyDetailsExpanded
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "${stringResource(R.string.shorten_permanent)} • $activeHost",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            val tpUsedThisHour = remember(historyList, currentTimeMs / 60_000L) {
                                                UrlShortener.getThirdPartyHourlyUsage(context, currentTimeMs)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Surface(
                                                    shape = MaterialTheme.shapes.extraSmall,
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                ) {
                                                    Text(
                                                        text = stringResource(
                                                            R.string.shorten_tp_hourly_usage,
                                                            tpUsedThisHour,
                                                            UrlShortener.THIRD_PARTY_HOURLY_LIMIT,
                                                        ),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                                listOf(
                                                    R.string.shorten_tp_chip_alias,
                                                    R.string.shorten_tp_chip_no_pin,
                                                    R.string.shorten_tp_chip_no_delete,
                                                ).forEach { tagRes ->
                                                    Surface(
                                                        shape = MaterialTheme.shapes.extraSmall,
                                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                                    ) {
                                                        Text(
                                                            text = stringResource(tagRes),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Icon(
                                            painter = painterResource(id = R.drawable.rounded_expand_more_24),
                                            contentDescription = stringResource(R.string.shorten_toggle_details),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .graphicsLayer { rotationZ = arrowRotation },
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = isThirdPartyDetailsExpanded,
                                        enter = fadeIn() + expandVertically(),
                                        exit = fadeOut() + shrinkVertically(),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = stringResource(R.string.shorten_third_party_notice),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = stringResource(R.string.third_party_notice_button),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .clip(MaterialTheme.shapes.extraSmall)
                                                    .clickable {
                                                        HapticUtil.performVirtualKeyHaptic(view)
                                                        showThirdPartyNoticeSheet = true
                                                    }
                                                    .padding(vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            } else {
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

                        if (!isThirdParty) {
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
                    visible = shortenedUrl != null,
                    enter = fadeIn() + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    ShortenedResultCard(
                        shortUrl = shortenedUrl,
                        onQrClick = { qrContentUri = it },
                        isExpired = resultExpired,
                    )
                }
            } else {
                ShortLinkHistorySection(
                    historyList = historyList,
                    currentTimeMs = currentTimeMs,
                    onHistoryChanged = { historyList = UrlShortener.getHistory(context) },
                    onQrClick = { qrContentUri = it },
                )
            }
        }
    }

    qrContentUri?.let { qrUri ->
        QrCodeSheet(
            contentUri = qrUri,
            onDismiss = { qrContentUri = null },
        )
    }

    if (showThirdPartyNoticeSheet) {
        ThirdPartyNoticeSheet(
            onDismiss = { showThirdPartyNoticeSheet = false },
        )
    }
}
