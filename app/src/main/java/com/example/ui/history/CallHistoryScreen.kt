package com.example.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.callhistory.CallHistoryLoadState
import com.example.domain.model.CallDirection
import com.example.domain.model.CallFilter
import com.example.ui.components.PhonixEmptyStateCard
import com.example.ui.components.PhonixSubScreenTopBar
import com.example.ui.recents.CallLogRowCard
import com.example.ui.recents.labelRes
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixThemeTokens

@Composable
fun CallHistoryScreen(
    selectedFilter: CallFilter,
    callHistoryState: CallHistoryLoadState,
    canDeleteEntries: Boolean,
    onFilterSelected: (CallFilter) -> Unit,
    onCallNumber: (String) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRequestCallLogPermission: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    val filterName = stringResource(id = selectedFilter.labelRes())
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }

    val filteredEntries = remember(callHistoryState, selectedFilter) {
        val entries = (callHistoryState as? CallHistoryLoadState.Loaded)?.entries.orEmpty()
        entries.filter { entry ->
            when (selectedFilter) {
                CallFilter.ALL -> true
                CallFilter.MISSED -> entry.direction == CallDirection.MISSED || entry.direction == CallDirection.REJECTED
                CallFilter.OUTGOING -> entry.direction == CallDirection.OUTGOING
                CallFilter.INCOMING -> entry.direction == CallDirection.INCOMING
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = PhonixDimens.MaxContentWidth),
    ) {
        PhonixSubScreenTopBar(
            title = stringResource(id = R.string.call_history_title),
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                horizontal = PhonixDimens.PageHorizontal,
                vertical = 8.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CallFilter.entries.forEach { filter ->
                        val selected = filter == selectedFilter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterSelected(filter) },
                            modifier = Modifier
                                .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                                .testTag("history_filter_${filter.name.lowercase()}"),
                            label = {
                                Text(
                                    text = stringResource(id = filter.labelRes()),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            shape = MaterialTheme.shapes.small,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = phonixColors.amberGlow,
                                selectedLabelColor = Color.White,
                                containerColor = phonixColors.glassSurface,
                                labelColor = colorScheme.onSurfaceVariant,
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) phonixColors.amberGlow else phonixColors.glassBorder,
                            ),
                        )
                    }
                }
            }

            when (callHistoryState) {
                CallHistoryLoadState.Loading -> {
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

                CallHistoryLoadState.DefaultDialerRequired -> {
                    item {
                        PhonixEmptyStateCard(
                            icon = Icons.Outlined.PhoneAndroid,
                            title = stringResource(id = R.string.recents_default_dialer_title),
                            body = stringResource(id = R.string.recents_default_dialer_body),
                            actionLabel = stringResource(id = R.string.action_set_default_dialer),
                            actionTestTag = "history_set_default_dialer_button",
                            onAction = onRequestDefaultDialer,
                        )
                    }
                }

                CallHistoryLoadState.PermissionRequired -> {
                    item {
                        PhonixEmptyStateCard(
                            icon = Icons.Outlined.History,
                            title = stringResource(id = R.string.recents_permission_title),
                            body = stringResource(id = R.string.recents_permission_body),
                            actionLabel = stringResource(id = R.string.action_grant_permission),
                            actionTestTag = "history_grant_permission_button",
                            onAction = onRequestCallLogPermission,
                        )
                    }
                }

                is CallHistoryLoadState.Error -> {
                    item {
                        PhonixEmptyStateCard(
                            icon = Icons.Outlined.History,
                            title = stringResource(id = R.string.call_history_empty_title, filterName),
                            body = callHistoryState.message,
                        )
                    }
                }

                is CallHistoryLoadState.Loaded -> {
                    if (filteredEntries.isEmpty()) {
                        item {
                            PhonixEmptyStateCard(
                                icon = Icons.Outlined.History,
                                title = stringResource(id = R.string.call_history_empty_title, filterName),
                                body = stringResource(id = R.string.call_history_empty_body),
                            )
                        }
                    } else {
                        items(filteredEntries, key = { it.id }) { entry ->
                            CallLogRowCard(
                                entry = entry,
                                onCallBack = { if (entry.number.isNotBlank()) onCallNumber(entry.number) },
                                trailingExtra = if (canDeleteEntries) {
                                    {
                                        IconButton(
                                            onClick = { pendingDeleteId = entry.id },
                                            modifier = Modifier.testTag("history_delete_${entry.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = stringResource(id = R.string.cd_delete_call_entry),
                                                tint = colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = {
                Text(
                    text = stringResource(id = R.string.call_history_delete_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(id = R.string.call_history_delete_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteId?.let(onDeleteEntry)
                        pendingDeleteId = null
                    },
                    modifier = Modifier.testTag("history_confirm_delete_button"),
                ) {
                    Text(
                        text = stringResource(id = R.string.action_delete),
                        color = phonixColors.danger,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}
