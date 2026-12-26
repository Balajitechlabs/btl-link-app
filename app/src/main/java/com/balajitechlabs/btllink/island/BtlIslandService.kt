package com.balajitechlabs.btllink.island

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import com.balajitechlabs.btllink.R
import com.balajitechlabs.btllink.data.UrlShortener
import com.sameerasw.island.sdk.BriefCardPayload
import com.sameerasw.island.sdk.HostInfo
import com.sameerasw.island.sdk.IslandCardShape
import com.sameerasw.island.sdk.IslandHostHandle
import com.sameerasw.island.sdk.IslandOptionPayload
import com.sameerasw.island.sdk.IslandPayload
import com.sameerasw.island.sdk.IslandSurfaceKey
import com.sameerasw.island.sdk.IslandTone
import com.sameerasw.island.sdk.compose.ComposeIslandProviderService
import com.sameerasw.island.sdk.compose.islandSnapshot
import kotlinx.coroutines.delay

class BtlIslandService : ComposeIslandProviderService() {
    companion object {
        private const val CARD_KEY = "links"
        private const val ICON_ID = "btl_link_icon"
        private const val ISLAND_PREFS = "btl_island_prefs"
        private const val OPT_SHOW_EXPIRED = "show_expired"
        private const val OPT_SHOW_COUNT_BADGE = "show_count_badge"
        private const val OPT_OPEN_IN_SHEET = "open_in_sheet"
    }

    private var historyState by mutableStateOf<List<UrlShortener.ShortLinkHistoryItem>>(emptyList())
    private var showExpiredState by mutableStateOf(false)
    private var showCountBadgeState by mutableStateOf(true)
    private var openInSheetState by mutableStateOf(true)
    private var hostHandle: IslandHostHandle? = null
    private var historyListener: SharedPreferences.OnSharedPreferenceChangeListener? = null
    private var cachedIcon: Bitmap? = null

    private fun islandPrefs(): SharedPreferences =
        getSharedPreferences(ISLAND_PREFS, MODE_PRIVATE)

    private fun loadOptions() {
        val prefs = islandPrefs()
        showExpiredState = prefs.getBoolean(OPT_SHOW_EXPIRED, false)
        showCountBadgeState = prefs.getBoolean(OPT_SHOW_COUNT_BADGE, true)
        openInSheetState = prefs.getBoolean(OPT_OPEN_IN_SHEET, true)
    }

    override fun onOptionChanged(key: String, checked: Boolean) {
        when (key) {
            OPT_SHOW_EXPIRED -> showExpiredState = checked
            OPT_SHOW_COUNT_BADGE -> showCountBadgeState = checked
            OPT_OPEN_IN_SHEET -> openInSheetState = checked
            else -> return
        }
        islandPrefs().edit().putBoolean(key, checked).apply()
        refreshAndPublish()
    }

    override fun onAttached(host: IslandHostHandle, info: HostInfo) {
        hostHandle = host
        loadOptions()
        refreshAndPublish()
        if (historyListener == null) {
            historyListener = UrlShortener.registerHistoryListener(this) {
                refreshAndPublish()
            }
        }
    }

    override fun onHostDetached() {
        historyListener?.let { UrlShortener.unregisterHistoryListener(this, it) }
        historyListener = null
        hostHandle = null
        super.onHostDetached()
    }

    override fun hasExpandedContent(itemKey: String): Boolean {
        return itemKey == IslandSurfaceKey.brief(CARD_KEY) ||
            IslandSurfaceKey.isCard(itemKey)
    }

    private fun refreshAndPublish() {
        val items = UrlShortener.getHistory(this)
        historyState = items
        val now = System.currentTimeMillis()
        val activeCount = items.count { !it.isExpired(now) }
        val subtitle = when {
            items.isEmpty() -> "No links yet"
            activeCount == 1 -> "1 active link"
            else -> "$activeCount active links"
        }
        val icon = cachedIcon ?: loadIconBitmap().also { cachedIcon = it }
        val assets = if (icon != null) mapOf(ICON_ID to icon) else emptyMap()

        val payload = IslandPayload(
            briefCards = listOf(
                BriefCardPayload(
                    key = CARD_KEY,
                    title = getString(R.string.app_name),
                    subtitle = subtitle,
                    iconId = if (icon != null) ICON_ID else null,
                    tone = IslandTone.ACCENT,
                    trailingText = if (showCountBadgeState && items.isNotEmpty()) "${items.size}" else null,
                    pageHeightDp = 260,
                    shape = IslandCardShape.SQUARE,
                    drawsContent = true,
                ),
            ),
            options = listOf(
                IslandOptionPayload(
                    key = OPT_OPEN_IN_SHEET,
                    title = "Open in bottom sheet",
                    checked = openInSheetState,
                ),
                IslandOptionPayload(
                    key = OPT_SHOW_EXPIRED,
                    title = "Show expired links",
                    checked = showExpiredState,
                ),
                IslandOptionPayload(
                    key = OPT_SHOW_COUNT_BADGE,
                    title = "Show count badge",
                    checked = showCountBadgeState,
                ),
            ),
        )
        hostHandle?.publish(payload, assets)
    }

    private fun loadIconBitmap(): Bitmap? = try {
        val drawable = ContextCompat.getDrawable(this, R.drawable.rounded_link_24) ?: return null
        val size = 96
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        bitmap
    } catch (_: Exception) {
        null
    }

    @Composable
    private fun BtlLogoMark(
        tint: Color,
        modifier: Modifier = Modifier,
    ) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(id = R.drawable.btl_logo_outer),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.fillMaxSize(),
            )
            Icon(
                painter = painterResource(id = R.drawable.btl_logo_b),
                contentDescription = getString(R.string.app_name),
                tint = tint,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    @Composable
    override fun ExpandedContent(itemKey: String) {
        val info = hostInfoState.value
        val items = historyState
        if (IslandSurfaceKey.isCard(itemKey)) {
            BriefSquareCardContent(
                itemKey = itemKey,
                items = items,
                info = info,
            )
        } else {
            BriefHistoryPageContent(
                itemKey = itemKey,
                items = items,
                info = info,
            )
        }
    }

    @Composable
    private fun BriefSquareCardContent(
        itemKey: String,
        items: List<UrlShortener.ShortLinkHistoryItem>,
        info: HostInfo?,
    ) {
        val now = System.currentTimeMillis()
        val activeCount = items.count { !it.isExpired(now) }
        val latest = items.firstOrNull()
        val accent = info?.accent?.let { Color(it) } ?: Color.White
        val contentColor = if (info?.darkTheme != false) Color.White else Color.Black
        val mutedColor = contentColor.copy(alpha = 0.68f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .islandSnapshot { hostHandle?.snapshot(itemKey, it) }
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                BtlLogoMark(
                    tint = accent,
                    modifier = Modifier.size(56.dp),
                )
                if (showCountBadgeState) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${items.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "$activeCount active",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = latest?.shortUrl?.removePrefix("https://")?.removePrefix("http://")
                        ?: "No short links yet",
                    fontSize = 12.sp,
                    color = mutedColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    @Composable
    private fun BriefHistoryPageContent(
        itemKey: String,
        items: List<UrlShortener.ShortLinkHistoryItem>,
        info: HostInfo?,
    ) {
        val density = LocalDensity.current
        val corner = with(density) { (info?.cornerPx ?: 48).toDp() }
        val contentColor = if (info?.darkTheme != false) Color.White else Color.Black
        val mutedColor = contentColor.copy(alpha = 0.65f)
        val surfaceColor = contentColor.copy(alpha = 0.08f)
        val accent = info?.accent?.let { Color(it) } ?: contentColor
        val now = System.currentTimeMillis()
        val recent = (if (showExpiredState) items else items.filter { !it.isExpired(now) }).take(4)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                .onSizeChanged { hostHandle?.resize(itemKey, it.height) }
                .islandSnapshot { hostHandle?.snapshot(itemKey, it) }
                .clip(RoundedCornerShape(corner))
                .clickable { hostHandle?.openApp(itemKey) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BtlLogoMark(
                            tint = accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = getString(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                        )
                    }
                    Text(
                        text = "+ New",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .clickable {
                                UrlShortener.setPendingOpenSheet(this@BtlIslandService, true)
                                hostHandle?.openApp(itemKey)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                if (recent.isEmpty()) {
                    Text(
                        text = "No shortened links yet. Tap to create one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedColor,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    recent.forEach { link ->
                        val isExpired = link.isExpired(now)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(surfaceColor)
                                .clickable {
                                    if (openInSheetState) {
                                        UrlShortener.setPendingOpenSheet(this@BtlIslandService, true)
                                    }
                                    UrlShortener.setPendingOpenUrl(
                                        context = this@BtlIslandService,
                                        url = link.shortUrl,
                                    )
                                    hostHandle?.openApp(itemKey)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.rounded_link_24),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = link.shortUrl.removePrefix("https://").removePrefix("http://"),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = link.getCompactRemainingLabel(this@BtlIslandService, now),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (isExpired) Color(0xFFFF6B6B) else mutedColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}
