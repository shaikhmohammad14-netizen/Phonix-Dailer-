package com.example.ui.outgoing

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CallPresentationStyle
import com.example.domain.model.PhoneAccountSummary
import com.example.telecom.ActiveCallModel
import com.example.telecom.AudioRoute
import com.example.telecom.CallAudioSnapshot
import com.example.telecom.CallStatus
import com.example.ui.call.StitchCallCanvas
import com.example.ui.call.StitchCallTopBar
import com.example.ui.call.StitchCallerAvatar
import com.example.ui.call.StitchControlTile
import com.example.ui.call.StitchEndCallButton
import com.example.ui.call.StitchGlassDock
import com.example.ui.call.StitchInCallDtmfPad
import com.example.ui.components.PhonixEmptyStateCard
import com.example.ui.components.PhonixSubScreenTopBar
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens

/**
 * PHONIX Screen 2 — Outgoing Call UI (faithful native implementation of phonix_outgoing_call.html).
 */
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
    presentationStyle: CallPresentationStyle = CallPresentationStyle.AURORA,
    onCycleStyle: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    onPreviewConnectNow: (() -> Unit)? = null,
    topOverlayContent: (@Composable () -> Unit)? = null,
    bottomOverlayPadding: PaddingValues = PaddingValues(0.dp),
    initialShowKeypad: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    var showKeypad by remember { mutableStateOf(initialShowKeypad) }
    androidx.compose.runtime.LaunchedEffect(initialShowKeypad) {
        if (initialShowKeypad) showKeypad = true
    }

    if (call == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .widthIn(max = PhonixDimens.MaxContentWidth),
        ) {
            PhonixSubScreenTopBar(
                title = stringResource(id = R.string.outgoing_call_title),
                onBack = onBack,
            )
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

    val simBadgeText = if (!call.accountLabel.isNullOrBlank()) {
        stringResource(id = R.string.call_badge_outgoing_sim, call.accountLabel)
    } else {
        stringResource(id = R.string.call_badge_outgoing_default)
    }

    val avatarSize = if (presentationStyle == CallPresentationStyle.MINIMAL) 76.dp else 112.dp

    StitchCallCanvas(
        presentationStyle = presentationStyle,
        photoUri = call.photoUri,
        previewPortraitRes = call.previewPortraitRes,
        haloIntensity = 0.22f,
        pulsingHalo = true,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = PhonixDimens.MaxContentWidth)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(bottomOverlayPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PhonixDimens.PageHorizontal, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    topOverlayContent?.invoke()
                    StitchCallTopBar(
                        statusText = simBadgeText,
                        statusDotColor = phonixColors.amberGlow,
                        presentationStyle = if (onPreviewConnectNow == null) presentationStyle else null,
                        onCycleStyle = if (onPreviewConnectNow == null) onCycleStyle else null,
                        onToggleTheme = onToggleTheme,
                        trailingChipLabel = if (onPreviewConnectNow != null) {
                            stringResource(id = R.string.call_action_connect_now)
                        } else {
                            null
                        },
                        trailingChipTestTag = "outgoing_connect_now_preview_button",
                        onTrailingChipClick = onPreviewConnectNow,
                        statusTestTag = "outgoing_status_pill",
                    )
                }

                // Center Caller Identity
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    StitchCallerAvatar(
                        callerName = call.callerDisplayName,
                        photoUri = call.photoUri,
                        previewPortraitRes = call.previewPortraitRes,
                        size = avatarSize,
                        ringActive = true,
                        pulsing = true,
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = recipientTitle,
                            style = MaterialTheme.typography.displayMedium,
                            color = colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("outgoing_caller_title"),
                        )
                        if (call.number.isNotBlank() && call.number != recipientTitle) {
                            Text(
                                text = call.number,
                                style = PhonixMonoStyles.callTimer,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = phonixColors.amberGlow,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    if (call.status == CallStatus.SELECT_PHONE_ACCOUNT && availableAccounts.isNotEmpty()) {
                        StitchGlassDock(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(16.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.keypad_choose_sim_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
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

                    AnimatedVisibility(visible = showKeypad) {
                        StitchInCallDtmfPad(
                            onDigit = onPlayDtmf,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Bottom Pre-connect 3-Button Glass Dock + Centered End Call
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    StitchGlassDock(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 28.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            StitchControlTile(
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
                            StitchControlTile(
                                icon = Icons.Outlined.Dialpad,
                                label = stringResource(id = R.string.active_call_control_keypad),
                                active = showKeypad,
                                enabled = true,
                                testTag = "outgoing_keypad_button",
                                onClick = { showKeypad = !showKeypad },
                            )
                            StitchControlTile(
                                icon = Icons.AutoMirrored.Outlined.VolumeUp,
                                label = stringResource(id = R.string.active_call_control_speaker),
                                active = audioState.activeRoute == AudioRoute.SPEAKER,
                                enabled = AudioRoute.SPEAKER in audioState.supportedRoutes,
                                testTag = "outgoing_speaker_button",
                                onClick = onToggleSpeaker,
                            )
                        }
                    }

                    StitchEndCallButton(
                        contentDescription = stringResource(id = R.string.outgoing_call_action_end),
                        onClick = onEndCall,
                        testTag = "outgoing_end_button",
                    )
                }
            }
        }
    }
}
