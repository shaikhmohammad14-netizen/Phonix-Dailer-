package com.example.ui.contactdetails

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.callhistory.CallHistoryLoadState
import com.example.domain.model.ContactDetail
import com.example.ui.components.PhonixCircleIconButton
import com.example.ui.components.PhonixGlassPanel
import com.example.ui.components.PhonixSubScreenTopBar
import com.example.ui.recents.CallLogRowCard
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens
import com.example.util.T9ContactMatcher

@Composable
fun ContactDetailsScreen(
    contact: ContactDetail?,
    isFavorite: Boolean,
    callHistoryState: CallHistoryLoadState,
    onCallNumber: (String) -> Unit,
    onMessageNumber: (String) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onShareContact: (String, String?) -> Unit,
    onEditContact: (Long, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    val primaryNumber = contact?.phoneNumbers?.firstOrNull()?.number

    val matchingHistory = remember(contact, callHistoryState) {
        if (contact == null || callHistoryState !is CallHistoryLoadState.Loaded) {
            emptyList()
        } else {
            val contactDigitNumbers = contact.phoneNumbers
                .map { it.number.filter { ch -> ch.isDigit() } }
                .filter { it.isNotEmpty() }
                .toSet()
            callHistoryState.entries.filter { entry ->
                val entryDigits = entry.number.filter { it.isDigit() }
                entry.displayName.equals(contact.displayName, ignoreCase = true) ||
                    (entryDigits.isNotEmpty() && contactDigitNumbers.any {
                        it.endsWith(entryDigits) || entryDigits.endsWith(it)
                    })
            }.take(10)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = PhonixDimens.MaxContentWidth),
    ) {
        PhonixSubScreenTopBar(
            title = stringResource(id = R.string.contact_details_title),
            onBack = onBack,
            trailingAction = if (contact != null && contact.lookupKey.isNotBlank()) {
                {
                    PhonixCircleIconButton(
                        icon = Icons.Outlined.Edit,
                        contentDescription = stringResource(id = R.string.contact_details_action_edit),
                        onClick = { onEditContact(contact.id, contact.lookupKey) },
                        testTag = "contact_details_edit_button",
                    )
                }
            } else {
                null
            },
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                horizontal = PhonixDimens.PageHorizontal,
                vertical = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                PhonixGlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_details_hero_card"),
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(24.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(phonixColors.amberGlow.copy(alpha = 0.14f))
                                .border(1.5.dp, phonixColors.amberGlow.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (contact != null) {
                                Text(
                                    text = T9ContactMatcher.initialsFor(contact.displayName),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = phonixColors.amberGlow,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.PersonOutline,
                                    contentDescription = null,
                                    tint = phonixColors.amberGlow,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = contact?.displayName ?: stringResource(id = R.string.contact_details_empty_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        if (contact == null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.contact_details_empty_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (contact != null) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                DetailQuickActionButton(
                                    icon = Icons.Outlined.Call,
                                    label = stringResource(id = R.string.contact_details_action_call),
                                    enabled = !primaryNumber.isNullOrBlank(),
                                    active = false,
                                    testTag = "contact_details_call_button",
                                    onClick = { primaryNumber?.let(onCallNumber) },
                                )
                                DetailQuickActionButton(
                                    icon = Icons.Outlined.Message,
                                    label = stringResource(id = R.string.contact_details_action_message),
                                    enabled = !primaryNumber.isNullOrBlank(),
                                    active = false,
                                    testTag = "contact_details_message_button",
                                    onClick = { primaryNumber?.let(onMessageNumber) },
                                )
                                DetailQuickActionButton(
                                    icon = if (isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                                    label = stringResource(
                                        id = if (isFavorite) {
                                            R.string.contact_details_action_favorited
                                        } else {
                                            R.string.contact_details_action_favorite
                                        },
                                    ),
                                    enabled = true,
                                    active = isFavorite,
                                    testTag = "contact_details_favorite_button",
                                    onClick = { onToggleFavorite(contact.id) },
                                )
                                DetailQuickActionButton(
                                    icon = Icons.Outlined.Share,
                                    label = stringResource(id = R.string.contact_details_action_share),
                                    enabled = true,
                                    active = false,
                                    testTag = "contact_details_share_button",
                                    onClick = { onShareContact(contact.displayName, primaryNumber) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                PhonixGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        text = stringResource(id = R.string.contact_details_phone_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val numbers = contact?.phoneNumbers.orEmpty()
                    if (numbers.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.contact_details_phone_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    } else {
                        numbers.forEachIndexed { index, item ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = phonixColors.glassBorder,
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                                    .clickable(role = Role.Button) { onCallNumber(item.number) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.number,
                                        style = PhonixMonoStyles.callTimer,
                                        color = colorScheme.onSurface,
                                    )
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                                PhonixCircleIconButton(
                                    icon = Icons.Rounded.Call,
                                    contentDescription = stringResource(
                                        id = R.string.cd_call_contact,
                                        item.number,
                                    ),
                                    onClick = { onCallNumber(item.number) },
                                    testTag = "contact_number_call_$index",
                                    tint = phonixColors.amberGlow,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(id = R.string.contact_details_history_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onBackground,
                )
            }

            if (callHistoryState !is CallHistoryLoadState.Loaded) {
                item {
                    PhonixGlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(
                            text = stringResource(id = R.string.contact_details_history_restricted),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else if (matchingHistory.isEmpty()) {
                item {
                    PhonixGlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(
                            text = stringResource(id = R.string.contact_details_history_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(matchingHistory, key = { it.id }) { entry ->
                    CallLogRowCard(
                        entry = entry,
                        onCallBack = { if (entry.number.isNotBlank()) onCallNumber(entry.number) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailQuickActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag),
            shape = CircleShape,
            color = if (active) phonixColors.amberGlow else phonixColors.glassSurfaceElevated,
            border = BorderStroke(
                1.dp,
                if (active) phonixColors.amberGlow else phonixColors.glassBorder,
            ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = when {
                        active -> Color.White
                        enabled -> colorScheme.onSurface
                        else -> colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
        )
    }
}
