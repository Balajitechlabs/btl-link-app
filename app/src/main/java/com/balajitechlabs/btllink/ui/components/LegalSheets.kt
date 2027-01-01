package com.balajitechlabs.btllink.ui.components

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.balajitechlabs.btllink.R
import com.balajitechlabs.btllink.util.AppUpdater
import com.balajitechlabs.btllink.util.HapticUtil

private const val ISGD_TERMS_URL = "https://is.gd/terms.php"
private const val ISGD_PRIVACY_URL = "https://is.gd/privacy.php"
private const val VGD_TERMS_URL = "https://v.gd/terms.php"
private const val VGD_PRIVACY_URL = "https://v.gd/privacy.php"

private fun openLegalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicySheet(
    onOpenThirdPartyNotice: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current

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
            SheetHeader(
                iconRes = R.drawable.rounded_shield_24,
                title = stringResource(R.string.privacy_policy_title),
                subtitle = stringResource(R.string.privacy_policy_subtitle),
            )

            SummaryChipStrip(
                chips = listOf("Zero trackers", "No accounts", "Local history", "FOSS"),
            )

            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                LegalInfoRow(
                    iconRes = R.drawable.rounded_shield_24,
                    title = stringResource(R.string.privacy_zero_trackers_title),
                    description = stringResource(R.string.privacy_zero_trackers_desc),
                )
                LegalInfoRow(
                    iconRes = R.drawable.rounded_history_24,
                    title = stringResource(R.string.privacy_local_history_title),
                    description = stringResource(R.string.privacy_local_history_desc),
                )
                LegalInfoRow(
                    iconRes = R.drawable.rounded_bolt_24,
                    title = stringResource(R.string.privacy_first_party_title),
                    description = stringResource(R.string.privacy_first_party_desc),
                )
                LegalInfoRow(
                    iconRes = R.drawable.rounded_link_24,
                    title = stringResource(R.string.privacy_third_party_title),
                    description = stringResource(R.string.privacy_third_party_desc),
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        onDismiss()
                        onOpenThirdPartyNotice()
                    },
                )
                LegalInfoRow(
                    iconRes = R.drawable.rounded_open_in_browser_24,
                    title = stringResource(R.string.privacy_open_source_title),
                    description = stringResource(R.string.privacy_open_source_desc),
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        openLegalUrl(context, AppUpdater.GITHUB_REPO_URL)
                    },
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThirdPartyNoticeSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current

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
            SheetHeader(
                iconRes = R.drawable.rounded_link_24,
                title = stringResource(R.string.third_party_notice_title),
                subtitle = stringResource(R.string.third_party_notice_subtitle),
            )

            SummaryChipStrip(
                chips = listOf("200/hr per IP", "Max 5 concurrent", "Permanent", "No PIN"),
            )

            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                LegalInfoRow(
                    iconRes = R.drawable.rounded_bolt_24,
                    title = stringResource(R.string.tp_rule_limits_title),
                    description = stringResource(R.string.tp_rule_limits_desc),
                )
                LegalInfoRow(
                    iconRes = R.drawable.rounded_history_24,
                    title = stringResource(R.string.tp_rule_permanent_title),
                    description = stringResource(R.string.tp_rule_permanent_desc),
                )
                LegalInfoRow(
                    iconRes = R.drawable.rounded_edit_24,
                    title = stringResource(R.string.tp_rule_features_title),
                    description = stringResource(R.string.tp_rule_features_desc),
                )
                LegalInfoRow(
                    iconRes = R.drawable.rounded_shield_24,
                    title = stringResource(R.string.tp_rule_privacy_title),
                    description = stringResource(R.string.tp_rule_privacy_desc),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.tp_links_header).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                    LegalLinkRow(
                        title = "is.gd Terms & Conditions",
                        url = ISGD_TERMS_URL,
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            openLegalUrl(context, ISGD_TERMS_URL)
                        },
                    )
                    LegalLinkRow(
                        title = "is.gd Privacy Policy",
                        url = ISGD_PRIVACY_URL,
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            openLegalUrl(context, ISGD_PRIVACY_URL)
                        },
                    )
                    LegalLinkRow(
                        title = "v.gd Terms & Conditions",
                        url = VGD_TERMS_URL,
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            openLegalUrl(context, VGD_TERMS_URL)
                        },
                    )
                    LegalLinkRow(
                        title = "v.gd Privacy Policy",
                        url = VGD_PRIVACY_URL,
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            openLegalUrl(context, VGD_PRIVACY_URL)
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryChipStrip(chips: List<String>) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        chips.forEach { label ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun SheetHeader(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(44.dp),
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(10.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LegalInfoRow(
    @DrawableRes iconRes: Int,
    title: String,
    description: String,
    onClick: (() -> Unit)? = null,
) {
    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .then(clickableModifier)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onClick != null) {
            Icon(
                painter = painterResource(id = R.drawable.rounded_open_in_browser_24),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp).size(16.dp),
            )
        }
    }
}

@Composable
private fun LegalLinkRow(
    title: String,
    url: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = url.removePrefix("https://"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.rounded_open_in_browser_24),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
