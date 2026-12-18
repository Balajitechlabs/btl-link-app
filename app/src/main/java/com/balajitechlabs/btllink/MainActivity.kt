package com.balajitechlabs.btllink

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.balajitechlabs.btllink.data.UrlShortener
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
                ShortenerStudioScreen(
                    initialTab = initialTab,
                    initialUrl = initialUrl,
                )
            }
        }
    }

    companion object {
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
    }
}
