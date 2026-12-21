package com.balajitechlabs.btllink

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import com.balajitechlabs.btllink.data.UrlShortener
import com.balajitechlabs.btllink.ui.screens.OnboardingScreen
import com.balajitechlabs.btllink.ui.screens.ShortenerStudioScreen
import com.balajitechlabs.btllink.ui.theme.BtlLinkTheme

class MainActivity : ComponentActivity() {
    private var requestedTab by mutableIntStateOf(0)
    private var requestedTabVersion by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pendingUrl = UrlShortener.consumePendingOpenUrl(this)
        if (pendingUrl != null) {
            runCatching {
                startActivity(
                    Intent(Intent.ACTION_VIEW, pendingUrl.toUri())
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            finish()
            return
        }

        if (UrlShortener.consumePendingOpenSheet(this)) {
            startActivity(
                Intent(this, ShareShortenActivity::class.java).apply {
                    putExtra(ShareShortenActivity.EXTRA_FROM_CLIPBOARD, true)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
            finish()
            return
        }

        enableEdgeToEdge()

        requestedTab = resolveInitialTab(intent)
        val initialUrl = UrlShortener.extractFirstUrl(intent.getStringExtra(Intent.EXTRA_TEXT)).orEmpty()

        setContent {
            BtlLinkTheme {
                var showOnboarding by remember {
                    mutableStateOf(!UrlShortener.isOnboardingCompleted(this@MainActivity))
                }

                DisposableEffect(this@MainActivity) {
                    val listener = UrlShortener.registerHistoryListener(this@MainActivity) {
                        if (!UrlShortener.isOnboardingCompleted(this@MainActivity)) {
                            showOnboarding = true
                        }
                    }
                    onDispose { UrlShortener.unregisterHistoryListener(this@MainActivity, listener) }
                }

                AnimatedContent(
                    targetState = showOnboarding,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "rootOnboardingTransition",
                ) { onboarding ->
                    if (onboarding) {
                        OnboardingScreen(
                            onFinished = {
                                UrlShortener.setOnboardingCompleted(this@MainActivity, true)
                                showOnboarding = false
                            },
                        )
                    } else {
                        LaunchedEffect(requestedTabVersion) {
                            // Keeps initial tab synced when opened via onNewIntent
                        }
                        ShortenerStudioScreen(
                            initialTab = requestedTab,
                            initialUrl = initialUrl,
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedTab = resolveInitialTab(intent)
        requestedTabVersion++
    }

    private fun resolveInitialTab(intent: Intent): Int {
        if (intent.getBooleanExtra(EXTRA_ESSENTIALS_OPEN_SETTINGS, false)) {
            return 2
        }
        val pendingTab = UrlShortener.consumePendingOpenTab(this)
        if (pendingTab != null) {
            return pendingTab
        }
        return intent.getIntExtra(EXTRA_INITIAL_TAB, 0)
    }

    override fun onResume() {
        super.onResume()
        val pendingUrl = UrlShortener.consumePendingOpenUrl(this)
        if (pendingUrl != null) {
            runCatching {
                startActivity(
                    Intent(Intent.ACTION_VIEW, pendingUrl.toUri())
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            return
        }
        val pendingTab = UrlShortener.consumePendingOpenTab(this)
        if (pendingTab != null) {
            requestedTab = pendingTab
            requestedTabVersion++
        }
    }

    companion object {
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
        const val EXTRA_HIGHLIGHT_LINK_ID = "extra_highlight_link_id"
        const val EXTRA_ESSENTIALS_OPEN_SETTINGS = "com.sameerasw.essentials.extra.OPEN_SETTINGS"
    }
}
