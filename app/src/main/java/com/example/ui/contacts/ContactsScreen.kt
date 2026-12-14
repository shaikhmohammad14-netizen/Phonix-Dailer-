package com.example.ui.contacts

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.contacts.ContactsLoadState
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
fun ContactsScreen(
    themeMode: PhonixThemeMode,
    searchQuery: String,
    contactsState: ContactsLoadState,
    onSearchQueryChanged: (String) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onOpenContactDetails: (Long) -> Unit,
    onCallNumber: (String) -> Unit,
    onAddContact: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    bottomContentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    val filteredContacts = remember(contactsState, searchQuery) {
        val list = (contactsState as? ContactsLoadState.Loaded)?.contacts.orEmpty()
        T9ContactMatcher.searchContactsByText(list, searchQuery)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = PhonixDimens.MaxContentWidth),
    ) {
        PhonixBrandHeader(
            title = stringResource(id = R.string.contacts_title),
            themeMode = themeMode,
            onToggleTheme = onToggleTheme,
            onOpenSettings = onOpenSettings,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = PhonixDimens.PageHorizontal,
                end = PhonixDimens.PageHorizontal,
                top = 4.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChanged,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("contacts_search_input"),
                        placeholder = {
                            Text(
                                text = stringResource(id = R.string.contacts_search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = stringResource(id = R.string.cd_search_icon),
                                tint = colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { onSearchQueryChanged("") },
                                    modifier = Modifier.testTag("contacts_search_clear_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(id = R.string.cd_clear_search),
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = phonixColors.glassSurface,
                            unfocusedContainerColor = phonixColors.glassSurface,
                            focusedBorderColor = phonixColors.amberGlow,
                            unfocusedBorderColor = phonixColors.glassBorder,
                        ),
                    )
                    PhonixCircleIconButton(
                        icon = Icons.Outlined.PersonAdd,
                        contentDescription = stringResource(id = R.string.cd_add_contact),
                        onClick = onAddContact,
                        testTag = "contacts_add_button",
                        tint = phonixColors.amberGlow,
                    )
                }
            }

            when (contactsState) {
                ContactsLoadState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = phonixColors.amberGlow)
                        }
                    }
                }

                ContactsLoadState.PermissionRequired -> {
                    item {
                        PhonixEmptyStateCard(
                            icon = Icons.Outlined.Contacts,
                            title = stringResource(id = R.string.contacts_permission_title),
                            body = stringResource(id = R.string.contacts_permission_body),
                            actionLabel = stringResource(id = R.string.action_grant_permission),
                            actionTestTag = "contacts_grant_permission_button",
                            onAction = onRequestContactsPermission,
                        )
                    }
                }

                is ContactsLoadState.Error -> {
                    item {
                        PhonixEmptyStateCard(
                            icon = Icons.Outlined.Contacts,
                            title = stringResource(id = R.string.contacts_empty_title),
                            body = contactsState.message,
                        )
                    }
                }

                is ContactsLoadState.Loaded -> {
                    if (filteredContacts.isEmpty()) {
                        item {
                            PhonixEmptyStateCard(
                                icon = Icons.Outlined.Contacts,
                                title = stringResource(id = R.string.contacts_empty_title),
                                body = stringResource(id = R.string.contacts_empty_body),
                                actionLabel = stringResource(id = R.string.contacts_add_new),
                                actionTestTag = "contacts_empty_add_button",
                                onAction = onAddContact,
                            )
                        }
                    } else {
                        items(filteredContacts, key = { it.id }) { contact ->
                            ContactRowCard(
                                contact = contact,
                                onClick = { onOpenContactDetails(contact.id) },
                                onCall = {
                                    contact.primaryNumber?.let(onCallNumber)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRowCard(
    contact: ContactSummary,
    onClick: () -> Unit,
    onCall: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    PhonixGlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("contact_row_${contact.id}"),
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(phonixColors.amberGlow.copy(alpha = 0.14f))
                    .border(1.dp, phonixColors.amberGlow.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = T9ContactMatcher.initialsFor(contact.displayName),
                    style = MaterialTheme.typography.titleSmall,
                    color = phonixColors.amberGlow,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!contact.primaryNumber.isNullOrBlank()) {
                PhonixCircleIconButton(
                    icon = Icons.Rounded.Call,
                    contentDescription = stringResource(id = R.string.cd_call_contact, contact.displayName),
                    onClick = onCall,
                    testTag = "contact_call_${contact.id}",
                    tint = phonixColors.amberGlow,
                )
            }
        }
    }
}
