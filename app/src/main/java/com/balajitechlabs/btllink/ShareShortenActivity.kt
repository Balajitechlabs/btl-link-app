package com.balajitechlabs.btllink

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.balajitechlabs.btllink.data.UrlShortener
import com.balajitechlabs.btllink.ui.components.BtlBottomSheet
import com.balajitechlabs.btllink.ui.components.ExpirationChipRow
import com.balajitechlabs.btllink.ui.components.QrCodeSheet
import com.balajitechlabs.btllink.ui.components.ShortLinkHistorySection
import com.balajitechlabs.btllink.ui.components.ShortenErrorBanner
import com.balajitechlabs.btllink.ui.components.ShortenPrimaryButton
import com.balajitechlabs.btllink.ui.components.ShortenedResultCard
import com.balajitechlabs.btllink.ui.theme.BtlLinkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ShareShortenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val rawText = when (intent.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            Intent.ACTION_PROCESS_TEXT -> intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            else -> intent.getStringExtra(Intent.EXTRA_TEXT)
        }
        val targetUrl = UrlShortener.extractFirstUrl(rawText)
        if (targetUrl == null) {
            Toast.makeText(this, getString(R.string.shorten_error_invalid_url), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContent {
            BtlLinkTheme {
                StandaloneShareSheet(
                    targetUrl = targetUrl,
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
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isMinimalMode = remember { UrlShortener.isShareSheetSimpleModeEnabled(context) }
    val showHistory = remember { UrlShortener.isShowHistoryInShareSheetEnabled(context) }
    val defaultExpiration = remember { UrlShortener.getDefaultExpiration(context) }

    var selectedExpiration by remember { mutableStateOf(defaultExpiration) }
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

    LaunchedEffect(historyList) {
        if (historyList.any { !it.isExpired(System.currentTimeMillis()) }) {
            while (true) {
                delay(4_000)
                if (UrlShortener.refreshHistoryStatuses(context)) {
                    historyList = UrlShortener.getHistory(context)
                }
            }
        }
    }

    val resultExpired = shortenedUrl?.let { url ->
        historyList.find { it.shortUrl == url }?.isExpired(currentTimeMs) ?: false
    } ?: false

    BtlBottomSheet(
        onDismissRequest = onDismiss,
        scrollState = rememberScrollState(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.btl_link_logo),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(R.string.shorten_url_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                TextButton(
                    onClick = {
                        context.startActivity(
                            Intent(context, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            },
                        )
                        onDismiss()
                    },
                ) {
                    Text(stringResource(R.string.shorten_tab_settings))
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceBright,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = targetUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp),
                )
            }

            if (isMinimalMode) {
                Text(
                    text = stringResource(R.string.shorten_share_sheet_using_defaults, defaultExpiration.label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                ExpirationChipRow(
                    selected = selectedExpiration,
                    onSelect = { selectedExpiration = it },
                )
            }

            ShortenPrimaryButton(
                isLoading = isShortening,
                onClick = {
                    isShortening = true
                    errorMessage = null
                    scope.launch {
                        try {
                            val result = UrlShortener.shortenUrl(
                                url = targetUrl,
                                expiration = if (isMinimalMode) defaultExpiration else selectedExpiration,
                                context = context,
                                autoCopyOnSuccess = true,
                            )
                            shortenedUrl = result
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
                shortUrl = shortenedUrl,
                onQrClick = { qrContentUri = it },
                isExpired = resultExpired,
            )

            if (showHistory) {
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
