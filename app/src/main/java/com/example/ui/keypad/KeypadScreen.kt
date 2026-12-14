package com.example.ui.keypad

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.contacts.ContactsLoadState
import com.example.domain.model.ContactSummary
import com.example.domain.model.PhoneAccountSummary
import com.example.domain.model.PhonixThemeMode
import com.example.telecom.CallPlacementResult
import com.example.ui.components.PhonixBrandHeader
import com.example.ui.components.PhonixGlassPanel
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens
import com.example.util.DialStringFormatter
import com.example.util.T9ContactMatcher

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeypadScreen(
    themeMode: PhonixThemeMode,
    dialedNumber: String,
    hapticEnabled: Boolean,
    contactsState: ContactsLoadState,
    availableAccounts: List<PhoneAccountSummary>,
    preferredSimAccountId: String?,
    callPlacementNotice: CallPlacementResult?,
    onKeyPressed: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onPasteNumber: (String) -> Unit,
    onSelectMatchedNumber: (String) -> Unit,
    onSaveNumberToContact: (String) -> Unit,
    onPlaceCall: (String?) -> Unit,
    onRequestCallPermission: () -> Unit,
    onDismissCallNotice: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSimSelection: () -> Unit,
    onOpenContacts: () -> Unit,
    bottomContentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    val haptic = LocalHapticFeedback.current
    val clipboardManager = LocalClipboardManager.current
    var showSimChooserDialog by remember { mutableStateOf(false) }

    val loadedContacts = (contactsState as? ContactsLoadState.Loaded)?.contacts.orEmpty()
    val matchedContacts: List<ContactSummary> = remember(loadedContacts, dialedNumber) {
        T9ContactMatcher.matchContacts(loadedContacts, dialedNumber, maxResults = 3)
    }

    val activeSimLabel = remember(availableAccounts, preferredSimAccountId) {
        availableAccounts.firstOrNull { it.id == preferredSimAccountId }?.label
            ?: if (availableAccounts.size == 1) availableAccounts.first().label else null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = PhonixDimens.MaxContentWidth),
    ) {
        PhonixBrandHeader(
            title = stringResource(id = R.string.keypad_title),
            subtitle = activeSimLabel,
            themeMode = themeMode,
            onToggleTheme = onToggleTheme,
            onOpenSettings = onOpenSettings,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = PhonixDimens.PageHorizontal,
                    end = PhonixDimens.PageHorizontal,
                    bottom = bottomContentPadding.calculateBottomPadding() + 20.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Live T9 / Number Smart-Match Panel (never auto-calls on tap; fills number cleanly)
            PhonixGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                when {
                    dialedNumber.isBlank() -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(id = R.string.keypad_smart_match_idle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("keypad_status_text"),
                            )
                            TextButton(
                                onClick = {
                                    val clip = clipboardManager.getText()?.text.orEmpty()
                                    if (clip.isNotBlank()) onPasteNumber(clip)
                                },
                                modifier = Modifier.testTag("keypad_paste_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentPaste,
                                    contentDescription = stringResource(id = R.string.cd_paste_number),
                                    tint = phonixColors.amberGlow,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(id = R.string.action_paste),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = phonixColors.amberGlow,
                                )
                            }
                        }
                    }

                    matchedContacts.isNotEmpty() -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            matchedContacts.forEach { contact ->
                                val number = contact.primaryNumber.orEmpty()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                                        .clickable(role = Role.Button) {
                                            if (number.isNotBlank()) onSelectMatchedNumber(number)
                                        }
                                        .padding(vertical = 4.dp)
                                        .testTag("keypad_match_${contact.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (number.isNotBlank()) {
                                            Text(
                                                text = number,
                                                style = PhonixMonoStyles.badge,
                                                color = phonixColors.amberGlow,
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.Contacts,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (contactsState is ContactsLoadState.PermissionRequired) {
                                    stringResource(id = R.string.keypad_smart_match_no_contacts)
                                } else {
                                    stringResource(id = R.string.keypad_smart_match_none, dialedNumber)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("keypad_status_text"),
                            )
                            TextButton(
                                onClick = { onSaveNumberToContact(dialedNumber) },
                                modifier = Modifier.testTag("keypad_save_contact_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PersonAdd,
                                    contentDescription = stringResource(id = R.string.cd_add_contact),
                                    tint = phonixColors.amberGlow,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(id = R.string.action_save_contact),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = phonixColors.amberGlow,
                                )
                            }
                        }
                    }
                }
            }

            // Tabular Mono Number Display & Backspace
            PhonixGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                elevated = true,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (dialedNumber.isEmpty()) {
                                stringResource(id = R.string.keypad_placeholder)
                            } else {
                                dialedNumber
                            },
                            style = if (dialedNumber.isEmpty()) {
                                MaterialTheme.typography.titleLarge
                            } else {
                                PhonixMonoStyles.dialDisplay
                            },
                            color = if (dialedNumber.isEmpty()) {
                                colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            } else {
                                colorScheme.onSurface
                            },
                            maxLines = 1,
                            modifier = Modifier.testTag("keypad_number_display"),
                        )
                    }

                    val backspaceCd = stringResource(id = R.string.cd_backspace)
                    Surface(
                        modifier = Modifier
                            .sizeIn(
                                minWidth = PhonixDimens.TouchTargetMin,
                                minHeight = PhonixDimens.TouchTargetMin,
                            )
                            .clip(CircleShape)
                            .combinedClickable(
                                enabled = dialedNumber.isNotEmpty(),
                                role = Role.Button,
                                onClick = {
                                    if (hapticEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onBackspace()
                                },
                                onLongClick = {
                                    if (hapticEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    onClearAll()
                                },
                            )
                            .semantics { contentDescription = backspaceCd }
                            .testTag("keypad_backspace_button"),
                        shape = CircleShape,
                        color = Color.Transparent,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                contentDescription = null,
                                tint = if (dialedNumber.isNotEmpty()) {
                                    colorScheme.onSurface
                                } else {
                                    colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                },
                            )
                        }
                    }
                }
            }

            // 4x3 Tactile Dialpad Grid
            val keyRows = DialStringFormatter.standardKeys.chunked(3)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                keyRows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        rowKeys.forEach { key ->
                            val cd = if (key.letters.isNotEmpty()) {
                                stringResource(
                                    id = R.string.cd_keypad_digit_with_letters,
                                    key.primary,
                                    key.letters,
                                )
                            } else {
                                stringResource(id = R.string.cd_keypad_digit, key.primary)
                            }
                            Surface(
                                modifier = Modifier
                                    .size(74.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        role = Role.Button,
                                        onClick = {
                                            if (hapticEnabled) {
                                                haptic.performHapticFeedback(
                                                    HapticFeedbackType.TextHandleMove,
                                                )
                                            }
                                            onKeyPressed(key.primary)
                                        },
                                        onLongClick = key.longPressChar?.let { longChar ->
                                            {
                                                if (hapticEnabled) {
                                                    haptic.performHapticFeedback(
                                                        HapticFeedbackType.LongPress,
                                                    )
                                                }
                                                onKeyPressed(longChar)
                                            }
                                        },
                                    )
                                    .semantics { contentDescription = cd }
                                    .testTag("keypad_key_${key.primary}"),
                                shape = CircleShape,
                                color = phonixColors.glassSurfaceElevated,
                                border = BorderStroke(1.dp, phonixColors.glassBorder),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = key.primary,
                                        style = PhonixMonoStyles.keypadDigit,
                                        color = colorScheme.onSurface,
                                    )
                                    if (key.letters.isNotEmpty()) {
                                        Text(
                                            text = key.letters,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(id = R.string.keypad_long_press_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            // Bottom Action Row: SIM | Call (with dual-SIM chooser if ask-every-time) | Contacts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KeypadSideAction(
                    icon = Icons.Outlined.SimCard,
                    label = activeSimLabel ?: stringResource(id = R.string.keypad_sim_label),
                    contentDescription = stringResource(id = R.string.cd_open_sim_selection),
                    testTag = "keypad_sim_button",
                    onClick = onOpenSimSelection,
                )

                val callCd = stringResource(id = R.string.cd_place_call)
                Surface(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .combinedClickable(
                            role = Role.Button,
                            onClick = {
                                if (hapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                if (DialStringFormatter.isDialable(dialedNumber) &&
                                    preferredSimAccountId == null &&
                                    availableAccounts.size > 1
                                ) {
                                    showSimChooserDialog = true
                                } else {
                                    onPlaceCall(null)
                                }
                            },
                        )
                        .semantics { contentDescription = callCd }
                        .testTag("keypad_call_button"),
                    shape = CircleShape,
                    color = phonixColors.amberGlow,
                    shadowElevation = 6.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }

                KeypadSideAction(
                    icon = Icons.Outlined.Contacts,
                    label = stringResource(id = R.string.keypad_contacts_label),
                    contentDescription = stringResource(id = R.string.cd_open_contacts),
                    testTag = "keypad_contacts_button",
                    onClick = onOpenContacts,
                )
            }
        }
    }

    // Per-call Dual-SIM chooser (only shown when >1 real Telecom accounts exist and Ask is selected)
    if (showSimChooserDialog) {
        AlertDialog(
            onDismissRequest = { showSimChooserDialog = false },
            title = {
                Text(
                    text = stringResource(id = R.string.keypad_choose_sim_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableAccounts.forEach { account ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                                .clickable(role = Role.Button) {
                                    showSimChooserDialog = false
                                    onPlaceCall(account.id)
                                }
                                .padding(vertical = 10.dp)
                                .testTag("keypad_pick_sim_${account.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SimCard,
                                contentDescription = null,
                                tint = phonixColors.amberGlow,
                            )
                            Text(
                                text = account.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSimChooserDialog = false }) {
                    Text(
                        text = stringResource(id = R.string.action_cancel),
                        color = phonixColors.amberGlow,
                    )
                }
            },
        )
    }

    // Honest call placement outcome / permission dialog
    if (callPlacementNotice != null && callPlacementNotice !is CallPlacementResult.Placed) {
        val isMissingPermission = callPlacementNotice is CallPlacementResult.MissingCallPermission
        val title = when (callPlacementNotice) {
            CallPlacementResult.MissingCallPermission -> stringResource(id = R.string.keypad_call_permission_title)
            CallPlacementResult.EmptyNumber -> stringResource(id = R.string.keypad_title)
            CallPlacementResult.DelegatedToSystemEmergency -> stringResource(id = R.string.keypad_title)
            else -> stringResource(id = R.string.keypad_call_failed_title)
        }
        val body = when (callPlacementNotice) {
            CallPlacementResult.MissingCallPermission -> stringResource(id = R.string.keypad_call_permission_body)
            CallPlacementResult.EmptyNumber -> stringResource(id = R.string.keypad_enter_number_first)
            CallPlacementResult.TelecomUnavailable -> stringResource(id = R.string.keypad_telecom_unavailable)
            CallPlacementResult.DelegatedToSystemEmergency -> stringResource(id = R.string.keypad_emergency_delegated)
            is CallPlacementResult.Failed -> callPlacementNotice.reason
            CallPlacementResult.Placed -> ""
        }
        AlertDialog(
            onDismissRequest = onDismissCallNotice,
            title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
            text = { Text(text = body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                if (isMissingPermission) {
                    TextButton(
                        onClick = {
                            onDismissCallNotice()
                            onRequestCallPermission()
                        },
                        modifier = Modifier.testTag("keypad_grant_call_permission_button"),
                    ) {
                        Text(
                            text = stringResource(id = R.string.action_grant_permission),
                            color = phonixColors.amberGlow,
                        )
                    }
                } else {
                    TextButton(
                        onClick = onDismissCallNotice,
                        modifier = Modifier.testTag("keypad_notice_dismiss_button"),
                    ) {
                        Text(
                            text = stringResource(id = R.string.action_close),
                            color = phonixColors.amberGlow,
                        )
                    }
                }
            },
            dismissButton = if (isMissingPermission) {
                {
                    TextButton(onClick = onDismissCallNotice) {
                        Text(text = stringResource(id = R.string.action_cancel))
                    }
                }
            } else {
                null
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadSideAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .combinedClickable(role = Role.Button, onClick = onClick)
                .semantics { this.contentDescription = contentDescription }
                .testTag(testTag),
            shape = CircleShape,
            color = phonixColors.glassSurface,
            border = BorderStroke(1.dp, phonixColors.glassBorder),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorScheme.onSurface,
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
