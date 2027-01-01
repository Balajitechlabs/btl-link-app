package com.balajitechlabs.btllink.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
 * Vertical selectable list grouping all supported domains (first-party BTL and third-party)
 * with clear visual hierarchy, animated selection state, and capability labels.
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
            DomainGroupSection(
                label = "FIRST-PARTY • BTL",
                domains = firstPartyDomains,
                selectedDomain = selectedDomain,
                isThirdPartyGroup = false,
                onDomainSelected = onDomainSelected,
            )
        }
        if (thirdPartyDomains.isNotEmpty()) {
            DomainGroupSection(
                label = "THIRD-PARTY • EXTERNAL",
                domains = thirdPartyDomains,
                selectedDomain = selectedDomain,
                isThirdPartyGroup = true,
                onDomainSelected = onDomainSelected,
            )
        }
    }
}

@Composable
private fun DomainGroupSection(
    label: String,
    domains: List<String>,
    selectedDomain: String,
    isThirdPartyGroup: Boolean,
    onDomainSelected: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            domains.forEach { domain ->
                DomainOptionRow(
                    domain = domain,
                    isSelected = domain.equals(selectedDomain, ignoreCase = true),
                    isThirdParty = isThirdPartyGroup,
                    onClick = { onDomainSelected(domain) },
                )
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

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "domainRowBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        } else {
            Color.Transparent
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "domainRowBorder",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                HapticUtil.performUIHaptic(view)
                onClick()
            }
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            },
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else if (isThirdParty) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        id = when {
                            isSelected -> R.drawable.rounded_check_24
                            isThirdParty -> R.drawable.rounded_link_24
                            else -> R.drawable.rounded_bolt_24
                        },
                    ),
                    contentDescription = null,
                    tint = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        isThirdParty -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = host,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isThirdParty) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                    ) {
                        Text(
                            text = stringResource(badgeRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isThirdParty) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_link_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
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
            }

            DomainPickerList(
                selectedDomain = selectedDomain,
                onDomainSelected = { domain ->
                    onDomainSelected(domain)
                    onDismiss()
                },
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        HapticUtil.performVirtualKeyHaptic(view)
                        onDismiss()
                        onOpenThirdPartyNotice()
                    },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceBright,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_shield_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.third_party_notice_button),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_open_in_browser_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
