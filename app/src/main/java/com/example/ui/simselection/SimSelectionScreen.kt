package com.example.ui.simselection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.telecom.CallingAccountsState
import com.example.ui.components.PhonixEmptyStateCard
import com.example.ui.components.PhonixSubScreenTopBar
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens

@Composable
fun SimSelectionScreen(
    accountsState: CallingAccountsState,
    preferredSimAccountId: String?,
    onSelectPreferredSim: (String?) -> Unit,
    onRequestPhoneStatePermission: () -> Unit,
    onOpenSystemCallingAccounts: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = PhonixDimens.MaxContentWidth),
    ) {
        PhonixSubScreenTopBar(
            title = stringResource(id = R.string.sim_selection_title),
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                horizontal = PhonixDimens.PageHorizontal,
                vertical = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (accountsState.permissionRequired) {
                item {
                    PhonixEmptyStateCard(
                        icon = Icons.Outlined.SimCard,
                        title = stringResource(id = R.string.sim_selection_permission_title),
                        body = stringResource(id = R.string.sim_selection_permission_body),
                        actionLabel = stringResource(id = R.string.action_grant_permission),
                        actionTestTag = "sim_grant_permission_button",
                        onAction = onRequestPhoneStatePermission,
                    )
                }
            } else if (accountsState.accounts.isEmpty()) {
                item {
                    PhonixEmptyStateCard(
                        icon = Icons.Outlined.SimCard,
                        title = stringResource(id = R.string.sim_selection_empty_title),
                        body = stringResource(id = R.string.sim_selection_empty_body),
                    )
                }
            } else {
                // Ask / System default option
                item {
                    SimAccountCard(
                        title = stringResource(id = R.string.sim_selection_ask_title),
                        subtitle = stringResource(id = R.string.sim_selection_ask_desc),
                        selected = preferredSimAccountId == null,
                        testTag = "sim_option_system_default",
                        onClick = { onSelectPreferredSim(null) },
                    )
                }

                // Real dynamically discovered Telecom calling accounts
                items(accountsState.accounts, key = { it.id }) { account ->
                    val slotText = account.slotIndex?.let {
                        stringResource(id = R.string.sim_selection_slot_label, it + 1)
                    }.orEmpty()
                    SimAccountCard(
                        title = account.label,
                        subtitle = slotText,
                        selected = preferredSimAccountId == account.id,
                        testTag = "sim_option_${account.id}",
                        onClick = { onSelectPreferredSim(account.id) },
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onOpenSystemCallingAccounts,
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                        .testTag("sim_open_system_accounts_button"),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, phonixColors.glassBorder),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        tint = phonixColors.amberGlow,
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text(
                        text = stringResource(id = R.string.sim_selection_system_accounts_cta),
                        color = colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun SimAccountCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = phonixColors.glassSurfaceElevated,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) phonixColors.amberGlow else phonixColors.glassBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.SimCard,
                    contentDescription = null,
                    tint = phonixColors.amberGlow,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = PhonixMonoStyles.badge,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(id = R.string.theme_selected_badge),
                    tint = phonixColors.amberGlow,
                )
            }
        }
    }
}
