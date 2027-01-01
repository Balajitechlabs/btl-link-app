package com.balajitechlabs.btllink.ui.components

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetTitleHeader(
                iconRes = R.drawable.rounded_shield_24,
                title = stringResource(R.string.privacy_policy_title),
                subtitle = stringResource(R.string.privacy_policy_subtitle),
            )

            SheetChipStrip(
                labelResList = listOf(
                    R.string.privacy_chip_trackers,
                    R.string.privacy_chip_accounts,
                    R.string.privacy_chip_history,
                    R.string.privacy_chip_foss,
                ),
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetTitleHeader(
                iconRes = R.drawable.rounded_link_24,
                title = stringResource(R.string.third_party_notice_title),
                subtitle = stringResource(R.string.third_party_notice_subtitle),
            )

            SheetChipStrip(
                labelResList = listOf(
                    R.string.tp_chip_rate_ip,
                    R.string.tp_chip_concurrent,
                    R.string.tp_chip_permanent,
                    R.string.tp_chip_no_pin,
                ),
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

            SettingsSectionHeader(
                iconRes = R.drawable.rounded_open_in_browser_24,
                title = stringResource(R.string.tp_links_header),
            )

            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                LegalLinkRow(
                    titleRes = R.string.tp_policy_isgd_terms,
                    url = ISGD_TERMS_URL,
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        openLegalUrl(context, ISGD_TERMS_URL)
                    },
                )
                LegalLinkRow(
                    titleRes = R.string.tp_policy_isgd_privacy,
                    url = ISGD_PRIVACY_URL,
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        openLegalUrl(context, ISGD_PRIVACY_URL)
                    },
                )
                LegalLinkRow(
                    titleRes = R.string.tp_policy_vgd_terms,
                    url = VGD_TERMS_URL,
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        openLegalUrl(context, VGD_TERMS_URL)
                    },
                )
                LegalLinkRow(
                    titleRes = R.string.tp_policy_vgd_privacy,
                    url = VGD_PRIVACY_URL,
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        openLegalUrl(context, VGD_PRIVACY_URL)
                    },
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SheetChipStrip(labelResList: List<Int>) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        labelResList.forEach { labelRes ->
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun SheetTitleHeader(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
        )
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
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .then(clickableModifier),
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceBright),
        leadingContent = {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        },
        headlineContent = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        },
        supportingContent = {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = if (onClick != null) {
            {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_open_in_browser_24),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            null
        },
    )
}

@Composable
private fun LegalLinkRow(
    @StringRes titleRes: Int,
    url: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            painter = painterResource(id = R.drawable.rounded_open_in_browser_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = url.removePrefix("https://"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
