package com.example.ui.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ContactSummary
import com.example.domain.model.PhonixThemeMode
import com.example.ui.components.PhonixBrandHeader
import com.example.ui.components.PhonixCircleIconButton
import com.example.ui.components.PhonixEmptyStateCard
import com.example.ui.components.PhonixGlassPanel
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens
import com.example.util.T9ContactMatcher

@Composable
fun FavoritesScreen(
    themeMode: PhonixThemeMode,
    favoriteContacts: List<ContactSummary>,
    onCallNumber: (String) -> Unit,
    onOpenContactDetails: (Long) -> Unit,
    onMoveUp: (Long) -> Unit,
    onMoveDown: (Long) -> Unit,
    onRemoveFavorite: (Long) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenContacts: () -> Unit,
    bottomContentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = PhonixDimens.MaxContentWidth),
    ) {
        PhonixBrandHeader(
            title = stringResource(id = R.string.favorites_title),
            themeMode = themeMode,
            onToggleTheme = onToggleTheme,
            onOpenSettings = onOpenSettings,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = PhonixDimens.PageHorizontal,
                end = PhonixDimens.PageHorizontal,
                top = 8.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (favoriteContacts.isEmpty()) {
                item {
                    PhonixEmptyStateCard(
                        icon = Icons.Outlined.StarOutline,
                        title = stringResource(id = R.string.favorites_empty_title),
                        body = stringResource(id = R.string.favorites_empty_body),
                        actionLabel = stringResource(id = R.string.favorites_go_contacts),
                        actionTestTag = "favorites_browse_contacts_button",
                        onAction = onOpenContacts,
                    )
                }
            } else {
                itemsIndexed(favoriteContacts, key = { _, contact -> contact.id }) { index, contact ->
                    PhonixGlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(role = Role.Button) { onOpenContactDetails(contact.id) }
                            .testTag("favorite_card_${contact.id}"),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(phonixColors.amberGlow.copy(alpha = 0.16f))
                                    .border(1.dp, phonixColors.amberGlow.copy(alpha = 0.4f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = T9ContactMatcher.initialsFor(contact.displayName),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = phonixColors.amberGlow,
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!contact.primaryNumber.isNullOrBlank()) {
                                    Text(
                                        text = contact.primaryNumber,
                                        style = PhonixMonoStyles.badge,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onMoveUp(contact.id) },
                                enabled = index > 0,
                                modifier = Modifier.testTag("favorite_up_${contact.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowUpward,
                                    contentDescription = stringResource(id = R.string.cd_move_up),
                                )
                            }
                            IconButton(
                                onClick = { onMoveDown(contact.id) },
                                enabled = index < favoriteContacts.lastIndex,
                                modifier = Modifier.testTag("favorite_down_${contact.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDownward,
                                    contentDescription = stringResource(id = R.string.cd_move_down),
                                )
                            }
                            IconButton(
                                onClick = { onRemoveFavorite(contact.id) },
                                modifier = Modifier.testTag("favorite_remove_${contact.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(id = R.string.cd_remove_favorite),
                                    tint = colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!contact.primaryNumber.isNullOrBlank()) {
                                PhonixCircleIconButton(
                                    icon = Icons.Rounded.Call,
                                    contentDescription = stringResource(
                                        id = R.string.cd_call_contact,
                                        contact.displayName,
                                    ),
                                    onClick = { onCallNumber(contact.primaryNumber) },
                                    testTag = "favorite_call_${contact.id}",
                                    tint = phonixColors.amberGlow,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
