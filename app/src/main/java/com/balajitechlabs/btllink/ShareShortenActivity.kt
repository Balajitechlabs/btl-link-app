package com.balajitechlabs.btllink

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
import com.balajitechlabs.btllink.ui.theme.BtlLinkTheme
import com.balajitechlabs.btllink.util.HapticUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ShareShortenActivity : ComponentActivity() {
    companion object {
        const val ACTION_ESSENTIALS_SHORTEN_LINK = "com.sameerasw.essentials.action.SHORTEN_LINK"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isEssentialsIntent = intent.action == ACTION_ESSENTIALS_SHORTEN_LINK
        if (isEssentialsIntent) {
            UrlShortener.recordEssentialsIntent(this)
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
            finish()
            return
        }

        setContent {
            BtlLinkTheme {
                StandaloneShareSheet(
                    targetUrl = targetUrl,
                    clientAppHeader = if (isEssentialsIntent) "Essentials" else "BTL-link",
                    onDismiss = { finish() },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StandaloneShareSheet(
    targetUrl: String,
    clientAppHeader: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val isMinimalMode = remember { UrlShortener.isShareSheetSimpleModeEnabled(context) }
    val showHistoryTab = remember { UrlShortener.isShowHistoryInShareSheetEnabled(context) }
    val defaultExpiration = remember { UrlShortener.getDefaultExpiration(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var urlInput by remember { mutableStateOf(targetUrl) }
    var selectedExpiration by remember { mutableStateOf(defaultExpiration) }
    var customAliasInput by remember { mutableStateOf("") }
    var isAliasExpanded by remember { mutableStateOf(false) }
    var aliasAvailability by remember { mutableStateOf(UrlShortener.AliasAvailability.EMPTY) }
    var passcodeInput by remember { mutableStateOf("") }
    var isPasscodeExpanded by remember { mutableStateOf(false) }
    var stripTrackingEnabled by remember { mutableStateOf(UrlShortener.isAutoStripTrackingEnabled(context)) }
    var isShortening by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var shortenedUrl by remember { mutableStateOf<String?>(null) }
    var historyList by remember { mutableStateOf(UrlShortener.getHistory(context)) }
    var currentTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var qrContentUri by remember { mutableStateOf<String?>(null) }

    DisposableEffect(context) {
        val listener = UrlShortener.registerHistoryListener(context) {
            historyList = UrlShortener.getHistory(context)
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
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Essentials-style top bar: SegmentedPicker + square rounded Settings icon button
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
                            Text(
                                text = stringResource(R.string.shorten_share_sheet_using_defaults, defaultExpiration.label),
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
                }

                ShortenPrimaryButton(
                    isLoading = isShortening,
                    onClick = {
                        if (urlInput.isBlank()) {
                            errorMessage = resources.getString(R.string.shorten_error_invalid_url)
                            return@ShortenPrimaryButton
                        }
                        if (!isMinimalMode) {
                            if (aliasAvailability == UrlShortener.AliasAvailability.INVALID) {
                                errorMessage = resources.getString(R.string.shorten_error_invalid_alias)
                                return@ShortenPrimaryButton
                            }
                            if (aliasAvailability == UrlShortener.AliasAvailability.TAKEN) {
                                errorMessage = resources.getString(R.string.shorten_error_slug_conflict)
                                return@ShortenPrimaryButton
                            }
                            if (aliasAvailability == UrlShortener.AliasAvailability.RESERVED) {
                                errorMessage = resources.getString(R.string.shorten_error_reserved_alias)
                                return@ShortenPrimaryButton
                            }
                        }
                        isShortening = true
                        errorMessage = null
                        scope.launch {
                            try {
                                val result = UrlShortener.shortenUrl(
                                    url = urlInput,
                                    expiration = if (isMinimalMode) defaultExpiration else selectedExpiration,
                                    customSlug = if (isMinimalMode) null else customAliasInput,
                                    passcode = if (isMinimalMode) null else passcodeInput,
                                    stripTrackingOverride = if (isMinimalMode) null else stripTrackingEnabled,
                                    context = context,
                                    clientAppHeader = clientAppHeader,
                                    autoCopyOnSuccess = true,
                                )
                                shortenedUrl = result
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
                    },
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
}
