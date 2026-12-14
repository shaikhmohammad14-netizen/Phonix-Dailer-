package com.example.ui.recents

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.callhistory.CallHistoryLoadState
import com.example.domain.model.CallDirection
import com.example.domain.model.CallFilter
import com.example.domain.model.CallLogEntry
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
fun RecentsScreen(
    themeMode: PhonixThemeMode,
    activeSimLabel: String?,
    searchQuery: String,
    selectedFilter: CallFilter,
    favoriteContacts: List<ContactSummary>,
    callHistoryState: CallHistoryLoadState,
    onSearchQueryChanged: (String) -> Unit,
    onFilterSelected: (CallFilter) -> Unit,
    onCallNumber: (String) -> Unit,
    onOpenContactDetails: (Long) -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRequestCallLogPermission: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenKeypad: () -> Unit,
    onOpenFullHistory: () -> Unit,
    bottomContentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    val filteredCalls = remember(callHistoryState, selectedFilter, searchQuery) {
        val all = (callHistoryState as? CallHistoryLoadState.Loaded)?.entries.orEmpty()
        all.filter { entry ->
            val matchesFilter = when (selectedFilter) {
                CallFilter.ALL -> true
                CallFilter.MISSED -> entry.direction == CallDirection.MISSED || entry.direction == CallDirection.REJECTED
                CallFilter.OUTGOING -> entry.direction == CallDirection.OUTGOING
                CallFilter.INCOMING -> entry.direction == CallDirection.INCOMING
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                entry.number.contains(q, ignoreCase = true) ||
                (entry.displayName?.contains(q, ignoreCase = true) == true)
            matchesFilter && matchesQuery
        }.take(40)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = PhonixDimens.MaxContentWidth),
    ) {
        PhonixBrandHeader(
            title = stringResource(id = R.string.app_name),
            subtitle = activeSimLabel ?: stringResource(id = R.string.app_tagline),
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recents_search_input"),
                    placeholder = {
                        Text(
                            text = stringResource(id = R.string.recents_search_hint),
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
                                modifier = Modifier.testTag("recents_search_clear_button"),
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
            }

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
                                .testTag("recents_filter_${filter.name.lowercase()}"),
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

            // User-selected Speed Dial / Favorites strip (never fake)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(id = R.string.recents_speed_dial_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onBackground,
                    )
                    if (favoriteContacts.isEmpty()) {
                        PhonixGlassPanel(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.StarOutline,
                                    contentDescription = null,
                                    tint = phonixColors.amberGlow,
                                )
                                Text(
                                    text = stringResource(id = R.string.recents_speed_dial_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(favoriteContacts, key = { it.id }) { fav ->
                                Surface(
                                    modifier = Modifier
                                        .sizeIn(minWidth = 88.dp, minHeight = 88.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable(role = Role.Button) {
                                            onOpenContactDetails(fav.id)
                                        }
                                        .testTag("recents_favorite_${fav.id}"),
                                    shape = MaterialTheme.shapes.medium,
                                    color = phonixColors.glassSurfaceElevated,
                                    border = BorderStroke(1.dp, phonixColors.glassBorder),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                                text = T9ContactMatcher.initialsFor(fav.displayName),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = phonixColors.amberGlow,
                                            )
                                        }
                                        Text(
                                            text = fav.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(id = R.string.recents_recent_calls_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onBackground,
                    )
                    TextButton(
                        onClick = onOpenFullHistory,
                        modifier = Modifier
                            .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                            .testTag("recents_full_history_button"),
                    ) {
                        Text(
                            text = stringResource(id = R.string.action_view_all),
                            style = MaterialTheme.typography.labelLarge,
                            color = phonixColors.amberGlow,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(id = R.string.cd_open_full_history),
                            tint = phonixColors.amberGlow,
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
                                .padding(vertical = 24.dp),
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
                            actionTestTag = "recents_set_default_dialer_button",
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
                            actionTestTag = "recents_grant_call_log_button",
                            onAction = onRequestCallLogPermission,
                        )
                    }
                }

                is CallHistoryLoadState.Error -> {
                    item {
                        PhonixEmptyStateCard(
                            icon = Icons.Outlined.History,
                            title = stringResource(id = R.string.recents_empty_title),
                            body = callHistoryState.message,
                        )
                    }
                }

                is CallHistoryLoadState.Loaded -> {
                    if (filteredCalls.isEmpty()) {
                        item {
                            PhonixEmptyStateCard(
                                icon = Icons.Outlined.History,
                                title = stringResource(id = R.string.recents_empty_title),
                                body = stringResource(id = R.string.recents_empty_body),
                                actionLabel = stringResource(id = R.string.recents_open_keypad_cta),
                                actionTestTag = "recents_open_keypad_button",
                                onAction = onOpenKeypad,
                            )
                        }
                    } else {
                        items(filteredCalls, key = { it.id }) { entry ->
                            CallLogRowCard(
                                entry = entry,
                                onCallBack = { if (entry.number.isNotBlank()) onCallNumber(entry.number) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CallLogRowCard(
    entry: CallLogEntry,
    onCallBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailingExtra: (@Composable () -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    val isMissed = entry.direction == CallDirection.MISSED || entry.direction == CallDirection.REJECTED

    val (dirIcon, dirLabelRes, dirTint) = when (entry.direction) {
        CallDirection.INCOMING -> Triple(
            Icons.AutoMirrored.Rounded.CallReceived,
            R.string.call_direction_incoming,
            phonixColors.success,
        )
        CallDirection.OUTGOING -> Triple(
            Icons.AutoMirrored.Rounded.CallMade,
            R.string.call_direction_outgoing,
            phonixColors.amberGlow,
        )
        CallDirection.MISSED -> Triple(
            Icons.AutoMirrored.Rounded.CallMissed,
            R.string.call_direction_missed,
            phonixColors.danger,
        )
        CallDirection.REJECTED -> Triple(
            Icons.AutoMirrored.Rounded.CallMissed,
            R.string.call_direction_rejected,
            phonixColors.danger,
        )
        CallDirection.BLOCKED -> Triple(
            Icons.Outlined.Block,
            R.string.call_direction_blocked,
            colorScheme.onSurfaceVariant,
        )
    }

    val titleBase = entry.displayName?.takeIf { it.isNotBlank() }
        ?: entry.number.takeIf { it.isNotBlank() }
        ?: stringResource(id = R.string.call_unknown_caller)
    val titleText = if (entry.groupedCount > 1) "$titleBase (${entry.groupedCount})" else titleBase
    val timeText = remember(entry.timestampMillis) {
        T9ContactMatcher.formatLocalizedTimestamp(entry.timestampMillis)
    }
    val durationText = if (entry.durationSeconds > 0L) {
        T9ContactMatcher.formatDuration(entry.durationSeconds)
    } else {
        null
    }

    PhonixGlassPanel(
        modifier = modifier
            .fillMaxWidth()
            .testTag("call_log_row_${entry.id}"),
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
                    .background(dirTint.copy(alpha = 0.14f))
                    .border(1.dp, dirTint.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = dirIcon,
                    contentDescription = stringResource(id = dirLabelRes),
                    tint = dirTint,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isMissed) phonixColors.danger else colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(id = dirLabelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = dirTint,
                    )
                    if (timeText.isNotEmpty()) {
                        Text(
                            text = "• $timeText",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (durationText != null || !entry.phoneAccountLabel.isNullOrBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (durationText != null) {
                            Text(
                                text = durationText,
                                style = PhonixMonoStyles.badge,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!entry.phoneAccountLabel.isNullOrBlank()) {
                            Text(
                                text = entry.phoneAccountLabel,
                                style = PhonixMonoStyles.badge,
                                color = phonixColors.amberGlow,
                            )
                        }
                    }
                }
            }

            if (trailingExtra != null) {
                trailingExtra()
            }

            if (entry.number.isNotBlank()) {
                PhonixCircleIconButton(
                    icon = Icons.Rounded.Call,
                    contentDescription = stringResource(id = R.string.cd_call_contact, titleBase),
                    onClick = onCallBack,
                    testTag = "call_log_callback_${entry.id}",
                    tint = phonixColors.amberGlow,
                )
            }
        }
    }
}

fun CallFilter.labelRes(): Int = when (this) {
    CallFilter.ALL -> R.string.filter_all
    CallFilter.MISSED -> R.string.filter_missed
    CallFilter.OUTGOING -> R.string.filter_outgoing
    CallFilter.INCOMING -> R.string.filter_incoming
}
