package com.balajitechlabs.btllink.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.balajitechlabs.btllink.R
import com.balajitechlabs.btllink.data.UrlShortener
import com.balajitechlabs.btllink.util.HapticUtil
import kotlinx.coroutines.launch

private data class LinkActionButton(
    @DrawableRes val iconRes: Int,
    @StringRes val labelRes: Int,
    val onClick: () -> Unit,
)

fun copyShortLink(context: Context, shortUrl: String) {
    try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.link_fallback_label), shortUrl))
        Toast.makeText(context, context.getString(R.string.action_copy_clipboard), Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, context.getString(R.string.error_could_not_copy), Toast.LENGTH_SHORT).show()
    }
}

fun shareShortLink(context: Context, shortUrl: String) {
    try {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, shortUrl)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, null))
    } catch (_: Exception) {
        Toast.makeText(context, context.getString(R.string.error_no_share_app), Toast.LENGTH_SHORT).show()
    }
}

fun openShortLinkInspect(context: Context, shortUrl: String) {
    try {
        val suffix = if (UrlShortener.isThirdPartyDomain(shortUrl)) "-" else "+"
        val inspectUri = "$shortUrl$suffix".toUri()
        context.startActivity(
            Intent(Intent.ACTION_VIEW, inspectUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    } catch (_: Exception) {
        Toast.makeText(context, context.getString(R.string.error_open_link_inspector), Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpirationChipRow(
    selected: UrlShortener.Expiration,
    onSelect: (UrlShortener.Expiration) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        UrlShortener.Expiration.entries.forEach { exp ->
            FilterChip(
                selected = selected == exp,
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onSelect(exp)
                },
                label = {
                    Text(
                        if (exp == UrlShortener.Expiration.ONCE) {
                            stringResource(R.string.shorten_once_badge)
                        } else {
                            exp.label
                        },
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShortenPrimaryButton(
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    FilledIconButton(
        onClick = {
            HapticUtil.performVirtualKeyHaptic(view)
            onClick()
        },
        enabled = !isLoading,
        modifier = modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(18.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        if (isLoading) {
            LoadingIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_link_24),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.shorten_url_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun ShortenErrorBanner(
    errorMessage: String?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = errorMessage != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        errorMessage?.let { error ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectedLinkActionBar(
    shortUrl: String,
    onQrClick: (String) -> Unit,
    height: Dp,
    iconSize: Dp,
    outerCorner: Dp,
    outerPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val actions = listOf(
        LinkActionButton(R.drawable.rounded_content_copy_24, R.string.shorten_copy_link) {
            copyShortLink(context, shortUrl)
        },
        LinkActionButton(R.drawable.rounded_share_24, R.string.shorten_share_link) {
            shareShortLink(context, shortUrl)
        },
        LinkActionButton(R.drawable.rounded_qr_code_24, R.string.shorten_qr_link) {
            onQrClick(shortUrl)
        },
        LinkActionButton(R.drawable.rounded_visibility_24, R.string.shorten_inspect_link) {
            openShortLinkInspect(context, shortUrl)
        },
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(outerCorner))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(outerPadding),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        actions.forEachIndexed { index, action ->
            val shape = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes().shape
                actions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes().shape
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes().shape
            }
            FilledIconButton(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    action.onClick()
                },
                modifier = Modifier.weight(1f).height(height),
                shape = shape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceBright,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Icon(
                    painter = painterResource(id = action.iconRes),
                    contentDescription = stringResource(action.labelRes),
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

@Composable
fun ShortenedResultCard(
    shortUrl: String?,
    onQrClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    isExpired: Boolean = false,
) {
    AnimatedVisibility(
        visible = shortUrl != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        shortUrl?.let { url ->
            RoundedCardContainer(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceBright,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (isExpired) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = stringResource(R.string.shorten_status_expired),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.shorten_expired_unlinked),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.shorten_success_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = UrlShortener.formatDisplayUrl(url),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        ConnectedLinkActionBar(
                            shortUrl = url,
                            onQrClick = onQrClick,
                            height = 44.dp,
                            iconSize = 18.dp,
                            outerCorner = 16.dp,
                            outerPadding = 4.dp,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShortLinkHistorySection(
    historyList: List<UrlShortener.ShortLinkHistoryItem>,
    currentTimeMs: Long,
    onHistoryChanged: () -> Unit,
    onQrClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var pendingDeleteItem by remember { mutableStateOf<UrlShortener.ShortLinkHistoryItem?>(null) }
    var pendingClearAll by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Active, 2=Expired

    if (pendingDeleteItem != null || pendingClearAll) {
        val isSingle = pendingDeleteItem != null
        val singleItem = pendingDeleteItem
        val isSingleThirdParty = singleItem?.let { UrlShortener.isThirdPartyDomain(it.shortUrl) } == true
        val singleHost = singleItem?.let { UrlShortener.hostOf(it.shortUrl) ?: it.shortUrl }.orEmpty()
        val activeItems = historyList.filter { !it.isExpired(currentTimeMs) }
        val hasActiveRemote = activeItems.any { UrlShortener.canDeleteRemotely(it, currentTimeMs) }
        val hasActiveThirdParty = activeItems.any { UrlShortener.isThirdPartyDomain(it.shortUrl) }
        val isThirdPartyOnlyClear = !isSingle && !hasActiveRemote && hasActiveThirdParty
        val isMixedClear = !isSingle && hasActiveRemote && hasActiveThirdParty

        val dialogTitle = when {
            isSingleThirdParty -> stringResource(R.string.shorten_remove_third_party_title)
            isSingle -> stringResource(R.string.shorten_delete_confirm_title)
            isThirdPartyOnlyClear -> stringResource(R.string.shorten_clear_third_party_only_title)
            else -> stringResource(R.string.shorten_delete_clear_title)
        }
        val dialogMessage = when {
            isSingleThirdParty -> stringResource(R.string.shorten_remove_third_party_message, singleHost)
            isSingle -> stringResource(R.string.shorten_delete_confirm_message)
            isThirdPartyOnlyClear -> stringResource(R.string.shorten_clear_third_party_only_message)
            isMixedClear -> stringResource(R.string.shorten_clear_mixed_message)
            else -> stringResource(R.string.shorten_delete_clear_message)
        }
        val confirmLabelRes = if (isSingleThirdParty || isThirdPartyOnlyClear) {
            R.string.shorten_remove_expired
        } else {
            R.string.action_delete
        }

        AlertDialog(
            onDismissRequest = {
                if (!isDeleting) {
                    pendingDeleteItem = null
                    pendingClearAll = false
                }
            },
            title = { Text(dialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(dialogMessage)
                    singleItem?.let { item ->
                        Text(
                            text = UrlShortener.formatDisplayUrl(item.shortUrl),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        isDeleting = true
                        scope.launch {
                            val toastText = when {
                                isSingleThirdParty -> {
                                    UrlShortener.deleteFromHistory(context, singleItem.id)
                                    resources.getString(R.string.shorten_removed_third_party_history, singleHost)
                                }
                                singleItem != null -> {
                                    val ok = UrlShortener.deleteShortLink(context, singleItem)
                                    resources.getString(
                                        if (ok) R.string.shorten_delete_db_success else R.string.shorten_delete_db_failed,
                                    )
                                }
                                isThirdPartyOnlyClear -> {
                                    UrlShortener.clearHistoryAndDatabase(context)
                                    resources.getString(R.string.shorten_clear_mixed_success)
                                }
                                else -> {
                                    val ok = UrlShortener.clearHistoryAndDatabase(context)
                                    when {
                                        !ok -> resources.getString(R.string.shorten_delete_db_failed)
                                        isMixedClear -> resources.getString(R.string.shorten_clear_mixed_success)
                                        else -> resources.getString(R.string.shorten_delete_db_success)
                                    }
                                }
                            }
                            onHistoryChanged()
                            Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
                            isDeleting = false
                            pendingDeleteItem = null
                            pendingClearAll = false
                        }
                    },
                ) {
                    if (isDeleting) {
                        LoadingIndicator(modifier = Modifier.size(16.dp))
                    } else {
                        Text(
                            text = stringResource(confirmLabelRes),
                            color = if (isSingleThirdParty || isThirdPartyOnlyClear) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = {
                        pendingDeleteItem = null
                        pendingClearAll = false
                    },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (historyList.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceBright),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_history_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.shorten_history_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.shorten_history_empty_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            val activeCount = historyList.count { !it.isExpired(currentTimeMs) }
            val expiredCount = historyList.size - activeCount
            val thirdPartyCount = historyList.count { UrlShortener.isThirdPartyDomain(it.shortUrl) }
            val trimmedQuery = searchQuery.trim().lowercase()
            val filteredList = historyList.filter { item ->
                val matchesFilter = when (selectedFilter) {
                    1 -> !item.isExpired(currentTimeMs)
                    2 -> item.isExpired(currentTimeMs)
                    3 -> UrlShortener.isThirdPartyDomain(item.shortUrl)
                    else -> true
                }
                val matchesQuery = trimmedQuery.isEmpty() ||
                    item.shortUrl.lowercase().contains(trimmedQuery) ||
                    item.originalUrl.lowercase().contains(trimmedQuery) ||
                    item.slug.lowercase().contains(trimmedQuery)
                matchesFilter && matchesQuery
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.shorten_history_search_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                searchQuery = ""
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val filters = buildList {
                    add(0 to "${stringResource(R.string.shorten_filter_all)} (${historyList.size})")
                    add(1 to "${stringResource(R.string.shorten_filter_active)} ($activeCount)")
                    add(2 to "${stringResource(R.string.shorten_filter_expired)} ($expiredCount)")
                    if (thirdPartyCount > 0) {
                        add(3 to "${stringResource(R.string.shorten_filter_third_party)} ($thirdPartyCount)")
                    }
                }
                filters.forEach { (idx, label) ->
                    FilterChip(
                        selected = selectedFilter == idx,
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            selectedFilter = idx
                        },
                        label = { Text(label) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceBright,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.shorten_saved_links_count, filteredList.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (thirdPartyCount > 0) {
                        Text(
                            text = stringResource(
                                R.string.shorten_history_domain_breakdown,
                                historyList.size - thirdPartyCount,
                                thirdPartyCount,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (expiredCount > 0) {
                        TextButton(
                            onClick = {
                                HapticUtil.performVirtualKeyHaptic(view)
                                val removed = UrlShortener.removeExpiredFromHistory(context)
                                onHistoryChanged()
                                if (removed > 0) {
                                    Toast.makeText(
                                        context,
                                        resources.getString(R.string.shorten_cleaned_expired_count, removed),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.shorten_clean_expired),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            if (historyList.any { !it.isExpired(currentTimeMs) }) {
                                pendingClearAll = true
                            } else {
                                scope.launch {
                                    UrlShortener.clearHistoryAndDatabase(context)
                                    onHistoryChanged()
                                    Toast.makeText(
                                        context,
                                        resources.getString(R.string.shorten_removed_history),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        },
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_delete_24),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.shorten_clear_history),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }

            if (filteredList.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceBright,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.shorten_history_no_matches),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            } else {
                RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                    filteredList.forEach { item ->
                    val isExpired = item.isExpired(currentTimeMs)
                    val isThirdPartyItem = UrlShortener.isThirdPartyDomain(item.shortUrl)
                    val remainingLabel = item.getRemainingTimeLabel(context, currentTimeMs)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.surfaceBright)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = if (isExpired) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = remainingLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isExpired) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                if (isThirdPartyItem) {
                                    val hostLabel = UrlShortener.hostOf(item.shortUrl)
                                    if (hostLabel != null) {
                                        BadgeTextChip(hostLabel)
                                    } else {
                                        BadgeChip(R.string.shorten_third_party_badge)
                                    }
                                }
                                if (item.isOneTime) BadgeChip(R.string.shorten_once_badge)
                                if (item.isPasswordProtected) BadgeChip(R.string.shorten_pin_badge)
                            }

                            FilledIconButton(
                                onClick = {
                                    HapticUtil.performVirtualKeyHaptic(view)
                                    if (isExpired) {
                                        UrlShortener.deleteFromHistory(context, item.id)
                                        onHistoryChanged()
                                        Toast.makeText(
                                            context,
                                            resources.getString(R.string.shorten_removed_history),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    } else {
                                        pendingDeleteItem = item
                                    }
                                },
                                modifier = Modifier.size(28.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            ) {
                                Icon(
                                    painter = painterResource(
                                        id = if (isExpired || isThirdPartyItem) R.drawable.rounded_cancel_24 else R.drawable.rounded_delete_24,
                                    ),
                                    contentDescription = stringResource(
                                        if (isExpired || isThirdPartyItem) R.string.shorten_remove_expired else R.string.shorten_delete_link,
                                    ),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }

                        if (isExpired) {
                            Text(
                                text = stringResource(R.string.shorten_expired_unlinked),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Text(
                                text = item.originalUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text(
                                text = UrlShortener.formatDisplayUrl(item.shortUrl),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = item.originalUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            ConnectedLinkActionBar(
                                shortUrl = item.shortUrl,
                                onQrClick = onQrClick,
                                height = 36.dp,
                                iconSize = 16.dp,
                                outerCorner = 12.dp,
                                outerPadding = 2.dp,
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun BadgeChip(@StringRes labelRes: Int) {
    BadgeTextChip(stringResource(labelRes))
}

@Composable
private fun BadgeTextChip(label: String) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun ExpandableOptionalSection(
    @StringRes titleRes: Int,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .clickable(onClick = onToggle)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Icon(
                painter = painterResource(
                    id = if (isExpanded) R.drawable.rounded_cancel_24 else R.drawable.rounded_edit_24,
                ),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            content()
        }
    }
}
