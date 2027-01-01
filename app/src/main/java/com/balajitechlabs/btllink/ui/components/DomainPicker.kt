package com.balajitechlabs.btllink.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.balajitechlabs.btllink.R
import com.balajitechlabs.btllink.data.UrlShortener
import com.balajitechlabs.btllink.util.HapticUtil

/**
 * Vertical selectable domain list styled consistently with the app's RoundedCardContainer
 * and Material 3 ListItem rows.
 */
@Composable
fun DomainPickerList(
    selectedDomain: String,
    onDomainSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstPartyDomains = UrlShortener.SUPPORTED_DOMAINS.filterNot { UrlShortener.isThirdPartyDomain(it) }
    val thirdPartyDomains = UrlShortener.SUPPORTED_DOMAINS.filter { UrlShortener.isThirdPartyDomain(it) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (firstPartyDomains.isNotEmpty()) {
            SettingsSectionHeader(
                iconRes = R.drawable.rounded_bolt_24,
                title = stringResource(R.string.domain_group_first_party),
            )
            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                firstPartyDomains.forEach { domain ->
                    DomainOptionRow(
                        domain = domain,
                        isSelected = domain.equals(selectedDomain, ignoreCase = true),
                        isThirdParty = false,
                        onClick = { onDomainSelected(domain) },
                    )
                }
            }
        }
        if (thirdPartyDomains.isNotEmpty()) {
            SettingsSectionHeader(
                iconRes = R.drawable.rounded_link_24,
                title = stringResource(R.string.domain_group_third_party),
            )
            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                thirdPartyDomains.forEach { domain ->
                    DomainOptionRow(
                        domain = domain,
                        isSelected = domain.equals(selectedDomain, ignoreCase = true),
                        isThirdParty = true,
                        onClick = { onDomainSelected(domain) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DomainOptionRow(
    domain: String,
    isSelected: Boolean,
    isThirdParty: Boolean,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    val host = UrlShortener.hostOf(domain) ?: domain.removePrefix("https://").removePrefix("http://").trimEnd('/')
    val subtitleRes = if (isThirdParty) {
        R.string.domain_subtitle_third_party
    } else {
        R.string.domain_subtitle_first_party
    }
    val badgeRes = if (isThirdParty) {
        R.string.shorten_third_party_badge
    } else {
        R.string.domain_badge_btl
    }

    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable {
                HapticUtil.performUIHaptic(view)
                onClick()
            }
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            },
        colors = ListItemDefaults.colors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceBright
            },
        ),
        leadingContent = {
            Icon(
                painter = painterResource(
                    id = if (isThirdParty) R.drawable.rounded_link_24 else R.drawable.rounded_bolt_24,
                ),
                contentDescription = null,
                tint = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp),
            )
        },
        headlineContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = host,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = if (isThirdParty) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                ) {
                    Text(
                        text = stringResource(badgeRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isThirdParty) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        },
        supportingContent = {
            Text(
                text = stringResource(subtitleRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = {
            RadioButton(
                selected = isSelected,
                onClick = null,
            )
        },
    )
}

@Composable
fun ThirdPartyNoticeRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceBright)
            .clickable {
                HapticUtil.performVirtualKeyHaptic(view)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            painter = painterResource(id = R.drawable.rounded_shield_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.third_party_notice_button),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = stringResource(R.string.third_party_notice_row_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            painter = painterResource(id = R.drawable.rounded_open_in_browser_24),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DomainPickerSheet(
    selectedDomain: String,
    onDomainSelected: (String) -> Unit,
    onOpenThirdPartyNotice: () -> Unit,
    onDismiss: () -> Unit,
) {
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.shorten_settings_domain_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.shorten_settings_domain_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            DomainPickerList(
                selectedDomain = selectedDomain,
                onDomainSelected = { domain ->
                    onDomainSelected(domain)
                    onDismiss()
                },
            )

            RoundedCardContainer(modifier = Modifier.fillMaxWidth()) {
                ThirdPartyNoticeRow(
                    onClick = {
                        onDismiss()
                        onOpenThirdPartyNotice()
                    },
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
