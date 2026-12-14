package com.example.ui.outgoing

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.PhoneAccountSummary
import com.example.telecom.ActiveCallModel
import com.example.telecom.AudioRoute
import com.example.telecom.CallAudioSnapshot
import com.example.telecom.CallStatus
import com.example.ui.activecall.InCallDtmfPad
import com.example.ui.components.PhonixEmptyStateCard
import com.example.ui.components.PhonixGlassPanel
import com.example.ui.components.PhonixMilestonePill
import com.example.ui.components.PhonixSubScreenTopBar
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens

@Composable
fun OutgoingCallScreen(
    call: ActiveCallModel?,
    audioState: CallAudioSnapshot,
    availableAccounts: List<PhoneAccountSummary>,
    onSelectAccount: (String) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onPlayDtmf: (Char) -> Unit,
    onEndCall: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    var showKeypad by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = PhonixDimens.MaxContentWidth),
    ) {
        PhonixSubScreenTopBar(
            title = stringResource(id = R.string.outgoing_call_title),
            onBack = onBack,
        )

        if (call == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = PhonixDimens.PageHorizontal, vertical = 20.dp),
            ) {
                PhonixEmptyStateCard(
                    icon = Icons.Rounded.CallMade,
                    title = stringResource(id = R.string.call_no_active_banner),
                    body = stringResource(id = R.string.call_no_active_desc),
                )
            }
            return
        }

        val statusLabel = when (call.status) {
            CallStatus.SELECT_PHONE_ACCOUNT -> stringResource(id = R.string.call_status_select_account)
            CallStatus.CONNECTING -> stringResource(id = R.string.call_status_connecting)
            CallStatus.DISCONNECTING -> stringResource(id = R.string.call_status_disconnecting)
            else -> stringResource(id = R.string.call_status_dialing)
        }
        val recipientTitle = call.callerDisplayName?.takeIf { it.isNotBlank() }
            ?: call.number.takeIf { it.isNotBlank() }
            ?: stringResource(id = R.string.call_unknown_caller)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PhonixDimens.PageHorizontal, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PhonixMilestonePill(
                    text = statusLabel,
                    modifier = Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("outgoing_status_pill"),
                )
                if (!call.accountLabel.isNullOrBlank()) {
                    Text(
                        text = call.accountLabel,
                        style = PhonixMonoStyles.badge,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            PhonixGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(24.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(phonixColors.amberGlow.copy(alpha = 0.14f))
                            .border(1.5.dp, phonixColors.amberGlow.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonOutline,
                            contentDescription = null,
                            tint = phonixColors.amberGlow,
                            modifier = Modifier.size(42.dp),
                        )
                    }
                    Text(
                        text = recipientTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    if (call.number.isNotBlank() && call.number != recipientTitle) {
                        Text(
                            text = call.number,
                            style = PhonixMonoStyles.callTimer,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (call.status == CallStatus.SELECT_PHONE_ACCOUNT && availableAccounts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                PhonixGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        text = stringResource(id = R.string.keypad_choose_sim_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    availableAccounts.forEach { account ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                                .clickable(role = Role.Button) { onSelectAccount(account.id) }
                                .padding(vertical = 10.dp)
                                .testTag("outgoing_select_sim_${account.id}"),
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
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (showKeypad) {
                InCallDtmfPad(
                    onDigit = onPlayDtmf,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            PhonixGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    OutgoingControlButton(
                        icon = if (audioState.isMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                        label = stringResource(
                            id = if (audioState.isMuted) {
                                R.string.active_call_control_unmute
                            } else {
                                R.string.active_call_control_mute
                            },
                        ),
                        active = audioState.isMuted,
                        enabled = call.canMute || call.status != CallStatus.SELECT_PHONE_ACCOUNT,
                        testTag = "outgoing_mute_button",
                        onClick = onToggleMute,
                    )
                    OutgoingControlButton(
                        icon = Icons.Outlined.Dialpad,
                        label = stringResource(id = R.string.active_call_control_keypad),
                        active = showKeypad,
                        enabled = true,
                        testTag = "outgoing_keypad_button",
                        onClick = { showKeypad = !showKeypad },
                    )
                    OutgoingControlButton(
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        label = stringResource(id = R.string.active_call_control_speaker),
                        active = audioState.activeRoute == AudioRoute.SPEAKER,
                        enabled = AudioRoute.SPEAKER in audioState.supportedRoutes,
                        testTag = "outgoing_speaker_button",
                        onClick = onToggleSpeaker,
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        onClick = onEndCall,
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("outgoing_end_button"),
                        shape = CircleShape,
                        color = phonixColors.danger,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = stringResource(id = R.string.outgoing_call_action_end),
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutgoingControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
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
                .size(56.dp)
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
                        else -> colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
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
