package com.example.ui.activecall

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
import androidx.compose.material.icons.outlined.AddIcCall
import androidx.compose.material.icons.outlined.BluetoothAudio
import androidx.compose.material.icons.outlined.CallMerge
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.HeadsetMic
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SwapCalls
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.domain.model.CallPresentationStyle
import com.example.telecom.ActiveCallModel
import com.example.telecom.AudioRoute
import com.example.telecom.CallAudioSnapshot
import com.example.telecom.CallStatus
import com.example.ui.components.PhonixEmptyStateCard
import com.example.ui.components.PhonixGlassPanel
import com.example.ui.components.PhonixMilestonePill
import com.example.ui.components.PhonixSubScreenTopBar
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens
import com.example.util.DialStringFormatter
import com.example.util.T9ContactMatcher
import kotlinx.coroutines.delay

@Composable
fun ActiveCallScreen(
    call: ActiveCallModel?,
    secondaryCall: ActiveCallModel?,
    audioState: CallAudioSnapshot,
    presentationStyle: CallPresentationStyle,
    onToggleMute: () -> Unit,
    onSelectAudioRoute: (AudioRoute) -> Unit,
    onToggleHold: () -> Unit,
    onSwapCalls: () -> Unit,
    onMergeCalls: () -> Unit,
    onPlayDtmf: (Char) -> Unit,
    onAddCall: () -> Unit,
    onEndCall: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    var showDtmfPad by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var elapsedSeconds by remember(call?.id, call?.connectTimeMillis) { mutableLongStateOf(0L) }

    // Genuine Telecom connect-time clock — only runs when Telecom reports ACTIVE + connectTimeMillis > 0
    LaunchedEffect(call?.id, call?.status, call?.connectTimeMillis) {
        val connectTime = call?.connectTimeMillis ?: 0L
        if (call?.status == CallStatus.ACTIVE && connectTime > 0L) {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - connectTime) / 1000L).coerceAtLeast(0L)
                delay(1000L)
            }
        } else if (connectTime > 0L) {
            elapsedSeconds = ((System.currentTimeMillis() - connectTime) / 1000L).coerceAtLeast(0L)
        } else {
            elapsedSeconds = 0L
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = PhonixDimens.MaxContentWidth),
    ) {
        PhonixSubScreenTopBar(
            title = stringResource(id = R.string.active_call_title),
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
                    icon = Icons.Rounded.Call,
                    title = stringResource(id = R.string.call_no_active_banner),
                    body = stringResource(id = R.string.call_no_active_desc),
                )
            }
            return
        }

        val callerTitle = when {
            call.presentationRestricted -> stringResource(id = R.string.call_private_number)
            !call.callerDisplayName.isNullOrBlank() -> call.callerDisplayName
            call.number.isNotBlank() -> call.number
            else -> stringResource(id = R.string.call_unknown_caller)
        }

        val statusText = when (call.status) {
            CallStatus.HOLDING -> stringResource(id = R.string.call_status_holding)
            CallStatus.DISCONNECTING -> stringResource(id = R.string.call_status_disconnecting)
            CallStatus.DISCONNECTED -> call.disconnectReason ?: stringResource(id = R.string.call_status_disconnected)
            else -> stringResource(id = R.string.call_status_active)
        }

        val timerText = if (call.connectTimeMillis > 0L) {
            T9ContactMatcher.formatDuration(elapsedSeconds)
        } else {
            stringResource(id = R.string.active_call_timer_placeholder)
        }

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
                    text = statusText,
                    modifier = Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("active_call_status_pill"),
                )
                if (!call.accountLabel.isNullOrBlank()) {
                    Text(
                        text = call.accountLabel,
                        style = PhonixMonoStyles.badge,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (secondaryCall != null) {
                Spacer(modifier = Modifier.height(10.dp))
                val secondaryName = secondaryCall.callerDisplayName?.takeIf { it.isNotBlank() }
                    ?: secondaryCall.number.takeIf { it.isNotBlank() }
                    ?: stringResource(id = R.string.call_unknown_caller)
                PhonixGlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.active_call_secondary_on_hold, secondaryName),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = onSwapCalls,
                                modifier = Modifier.testTag("active_call_swap_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SwapCalls,
                                    contentDescription = null,
                                    tint = phonixColors.amberGlow,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(id = R.string.active_call_control_swap),
                                    color = phonixColors.amberGlow,
                                )
                            }
                            if (call.canMerge) {
                                TextButton(
                                    onClick = onMergeCalls,
                                    modifier = Modifier.testTag("active_call_merge_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CallMerge,
                                        contentDescription = null,
                                        tint = phonixColors.amberGlow,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(id = R.string.active_call_control_merge),
                                        color = phonixColors.amberGlow,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            PhonixGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                contentPadding = PaddingValues(24.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (presentationStyle != CallPresentationStyle.MINIMAL) {
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .background(phonixColors.amberGlow.copy(alpha = 0.14f))
                                .border(1.5.dp, phonixColors.amberGlow.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!call.callerDisplayName.isNullOrBlank()) {
                                Text(
                                    text = T9ContactMatcher.initialsFor(call.callerDisplayName),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = phonixColors.amberGlow,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.PersonOutline,
                                    contentDescription = null,
                                    tint = phonixColors.amberGlow,
                                    modifier = Modifier.size(40.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = callerTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("active_call_caller_title"),
                    )
                    Text(
                        text = timerText,
                        style = PhonixMonoStyles.callTimer,
                        color = phonixColors.amberGlow,
                        modifier = Modifier.testTag("active_call_timer"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (showDtmfPad) {
                InCallDtmfPad(
                    onDigit = onPlayDtmf,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            // 3x2 Live Telecom Call Control Dock
            val isOnHold = call.status == CallStatus.HOLDING
            val isSpeakerOn = audioState.activeRoute == AudioRoute.SPEAKER
            val hasMultipleRoutes = audioState.supportedRoutes.size > 2 ||
                AudioRoute.BLUETOOTH in audioState.supportedRoutes ||
                AudioRoute.WIRED_HEADSET in audioState.supportedRoutes

            PhonixGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                elevated = true,
                contentPadding = PaddingValues(20.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        ActiveControlButton(
                            icon = if (audioState.isMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                            label = stringResource(
                                id = if (audioState.isMuted) {
                                    R.string.active_call_control_unmute
                                } else {
                                    R.string.active_call_control_mute
                                },
                            ),
                            active = audioState.isMuted,
                            enabled = call.canMute || call.status == CallStatus.ACTIVE,
                            testTag = "active_call_mute_button",
                            onClick = onToggleMute,
                        )
                        ActiveControlButton(
                            icon = Icons.Outlined.Dialpad,
                            label = stringResource(id = R.string.active_call_control_keypad),
                            active = showDtmfPad,
                            enabled = true,
                            testTag = "active_call_keypad_button",
                            onClick = { showDtmfPad = !showDtmfPad },
                        )
                        ActiveControlButton(
                            icon = Icons.AutoMirrored.Outlined.VolumeUp,
                            label = stringResource(id = R.string.active_call_control_speaker),
                            active = isSpeakerOn,
                            enabled = AudioRoute.SPEAKER in audioState.supportedRoutes,
                            testTag = "active_call_speaker_button",
                            onClick = {
                                val next = if (isSpeakerOn) AudioRoute.EARPIECE else AudioRoute.SPEAKER
                                onSelectAudioRoute(next)
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        ActiveControlButton(
                            icon = if (isOnHold) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                            label = stringResource(
                                id = if (isOnHold) {
                                    R.string.active_call_control_resume
                                } else {
                                    R.string.active_call_control_hold
                                },
                            ),
                            active = isOnHold,
                            enabled = call.canHold,
                            testTag = "active_call_hold_button",
                            onClick = onToggleHold,
                        )
                        ActiveControlButton(
                            icon = Icons.Outlined.AddIcCall,
                            label = stringResource(id = R.string.active_call_control_add),
                            active = false,
                            enabled = true,
                            testTag = "active_call_add_button",
                            onClick = onAddCall,
                        )
                        ActiveControlButton(
                            icon = when (audioState.activeRoute) {
                                AudioRoute.BLUETOOTH -> Icons.Outlined.BluetoothAudio
                                AudioRoute.WIRED_HEADSET -> Icons.Outlined.HeadsetMic
                                else -> Icons.Outlined.PhoneInTalk
                            },
                            label = stringResource(id = R.string.active_call_control_audio),
                            active = audioState.activeRoute == AudioRoute.BLUETOOTH ||
                                audioState.activeRoute == AudioRoute.WIRED_HEADSET,
                            enabled = hasMultipleRoutes || audioState.supportedRoutes.size > 1,
                            testTag = "active_call_audio_route_button",
                            onClick = { showAudioDialog = true },
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            onClick = onEndCall,
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("active_call_end_button"),
                            shape = CircleShape,
                            color = phonixColors.danger,
                            shadowElevation = 6.dp,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CallEnd,
                                    contentDescription = stringResource(id = R.string.active_call_end),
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

    if (showAudioDialog) {
        AlertDialog(
            onDismissRequest = { showAudioDialog = false },
            title = {
                Text(
                    text = stringResource(id = R.string.active_call_audio_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    audioState.supportedRoutes.forEach { route ->
                        val selected = route == audioState.activeRoute
                        val label = when (route) {
                            AudioRoute.EARPIECE -> stringResource(id = R.string.audio_route_earpiece)
                            AudioRoute.SPEAKER -> stringResource(id = R.string.audio_route_speaker)
                            AudioRoute.WIRED_HEADSET -> stringResource(id = R.string.audio_route_headset)
                            AudioRoute.BLUETOOTH -> audioState.bluetoothDeviceNames.firstOrNull()
                                ?: stringResource(id = R.string.audio_route_bluetooth)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                                .clickable(role = Role.RadioButton) {
                                    onSelectAudioRoute(route)
                                    showAudioDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("audio_route_option_${route.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) phonixColors.amberGlow else colorScheme.onSurface,
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = phonixColors.amberGlow,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAudioDialog = false }) {
                    Text(
                        text = stringResource(id = R.string.action_close),
                        color = phonixColors.amberGlow,
                    )
                }
            },
        )
    }
}

@Composable
fun InCallDtmfPad(
    onDigit: (Char) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    PhonixGlassPanel(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(14.dp),
    ) {
        val rows = DialStringFormatter.standardKeys.chunked(3)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    row.forEach { key ->
                        Surface(
                            onClick = { onDigit(key.primary.first()) },
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("dtmf_key_${key.primary}"),
                            shape = CircleShape,
                            color = phonixColors.glassSurfaceElevated,
                            border = BorderStroke(1.dp, phonixColors.glassBorder),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key.primary,
                                    style = PhonixMonoStyles.keypadDigit,
                                    color = colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveControlButton(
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
            color = if (active) phonixColors.amberGlow else phonixColors.glassSurface,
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
            color = if (enabled) colorScheme.onSurfaceVariant else colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
        )
    }
}
