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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.balajitechlabs.btllink.data.UrlShortener
import com.balajitechlabs.btllink.ui.screens.OnboardingScreen
import com.balajitechlabs.btllink.ui.screens.ShortenerStudioScreen
import com.balajitechlabs.btllink.ui.theme.BtlLinkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialTab = intent.getIntExtra(EXTRA_INITIAL_TAB, 0)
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
                        ShortenerStudioScreen(
                            initialTab = initialTab,
                            initialUrl = initialUrl,
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
    }
}
