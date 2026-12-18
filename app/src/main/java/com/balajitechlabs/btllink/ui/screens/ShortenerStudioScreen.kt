package com.balajitechlabs.btllink.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.balajitechlabs.btllink.util.HapticUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ShortenerStudioScreen(
    initialTab: Int = 0,
    initialUrl: String = "",
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    var urlInput by remember { mutableStateOf(initialUrl) }
    var selectedExpiration by remember { mutableStateOf(UrlShortener.getDefaultExpiration(context)) }
    var customAliasInput by remember { mutableStateOf("") }
    var isAliasExpanded by remember { mutableStateOf(false) }
    var aliasAvailability by remember { mutableStateOf(UrlShortener.AliasAvailability.EMPTY) }
    var passcodeInput by remember { mutableStateOf("") }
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
    var shareSheetEnabled by remember { mutableStateOf(UrlShortener.isShowInShareSheetEnabled(context)) }
    var shareSheetHistory by remember { mutableStateOf(UrlShortener.isShowHistoryInShareSheetEnabled(context)) }
    var shareSheetSimple by remember { mutableStateOf(UrlShortener.isShareSheetSimpleModeEnabled(context)) }

    fun syncStateFromStore() {
        historyList = UrlShortener.getHistory(context)
        defaultExpiration = UrlShortener.getDefaultExpiration(context)
        autoCopySetting = UrlShortener.isAutoCopyEnabled(context)
        autoStripSetting = UrlShortener.isAutoStripTrackingEnabled(context)
        stripTrackingEnabled = autoStripSetting
        notificationSetting = UrlShortener.isNotificationEnabled(context)
        shareSheetEnabled = UrlShortener.isShowInShareSheetEnabled(context)
        shareSheetHistory = UrlShortener.isShowHistoryInShareSheetEnabled(context)
        shareSheetSimple = UrlShortener.isShareSheetSimpleModeEnabled(context)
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Essentials-inspired compact header with custom BTL-link badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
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
            }

            val tabs = listOf(0, 1, 2)
            val tabLabels = listOf(
                stringResource(R.string.shorten_tab_create),
                stringResource(R.string.shorten_tab_history),
                stringResource(R.string.shorten_tab_settings),
            )
            SegmentedPicker(
                items = tabs,
                selectedItem = selectedTab,
                onItemSelected = { selectedTab = it },
                labelProvider = { tabLabels[it] },
                modifier = Modifier.fillMaxWidth(),
                cornerShape = MaterialTheme.shapes.extraLarge.topStart,
            )

            when (selectedTab) {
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
                        onClick = {
                            if (urlInput.isBlank()) {
                                errorMessage = context.getString(R.string.shorten_error_invalid_url)
                                return@ShortenPrimaryButton
                            }
                            if (aliasAvailability == UrlShortener.AliasAvailability.INVALID) {
                                errorMessage = context.getString(R.string.shorten_error_invalid_alias)
                                return@ShortenPrimaryButton
                            }
                            if (aliasAvailability == UrlShortener.AliasAvailability.TAKEN) {
                                errorMessage = context.getString(R.string.shorten_error_slug_conflict)
                                return@ShortenPrimaryButton
                            }
                            if (aliasAvailability == UrlShortener.AliasAvailability.RESERVED) {
                                errorMessage = context.getString(R.string.shorten_error_reserved_alias)
                                return@ShortenPrimaryButton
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
                                    customAliasInput = ""
                                    passcodeInput = ""
                                    historyList = UrlShortener.getHistory(context)
                                    if (UrlShortener.isAutoCopyEnabled(context)) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.action_copy_clipboard),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                } catch (e: Exception) {
                                    errorMessage = context.getString(UrlShortener.mapErrorStringRes(e))
                                } finally {
                                    isShortening = false
                                }
                            }
                        },
                    )

                    ShortenErrorBanner(errorMessage = errorMessage)

                    ShortenedResultCard(
                        shortUrl = shortenedUrlResult,
                        onQrClick = { qrContentUri = it },
                        isExpired = resultExpired,
                    )
                }

                1 -> {
                    ShortLinkHistorySection(
                        historyList = historyList,
                        currentTimeMs = currentTimeMs,
                        onHistoryChanged = { historyList = UrlShortener.getHistory(context) },
                        onQrClick = { qrContentUri = it },
                    )
                }

                2 -> {
                    Text(
                        text = stringResource(R.string.shorten_settings_section_general),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp),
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

                    Text(
                        text = stringResource(R.string.shorten_settings_section_share_sheet),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 12.dp),
                    )

                    RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                        IconToggleItem(
                            iconRes = R.drawable.rounded_share_24,
                            title = stringResource(R.string.shorten_settings_share_sheet_enabled_title),
                            description = stringResource(R.string.shorten_settings_share_sheet_enabled_desc),
                            isChecked = shareSheetEnabled,
                            onCheckedChange = {
                                shareSheetEnabled = it
                                UrlShortener.setShowInShareSheetEnabled(context, it)
                            },
                        )

                        IconToggleItem(
                            iconRes = R.drawable.rounded_history_24,
                            title = stringResource(R.string.shorten_settings_share_sheet_history_title),
                            description = stringResource(R.string.shorten_settings_share_sheet_history_desc),
                            isChecked = shareSheetHistory,
                            enabled = shareSheetEnabled,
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
                            enabled = shareSheetEnabled,
                            onCheckedChange = {
                                shareSheetSimple = it
                                UrlShortener.setShareSheetSimpleModeEnabled(context, it)
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    qrContentUri?.let { qrUri ->
        QrCodeSheet(
            contentUri = qrUri,
            onDismiss = { qrContentUri = null },
        )
    }
}
