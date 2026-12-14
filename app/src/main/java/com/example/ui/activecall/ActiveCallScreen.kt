package com.example.ui.activecall

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AddIcCall
import androidx.compose.material.icons.outlined.BluetoothAudio
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.HeadsetMic
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CallPresentationStyle
import com.example.telecom.ActiveCallModel
import com.example.telecom.AudioRoute
import com.example.telecom.AudioRouteController
import com.example.telecom.CallAudioSnapshot
import com.example.telecom.CallStatus
import com.example.ui.call.StitchAudioRouteDialog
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
import com.example.util.T9ContactMatcher
import kotlinx.coroutines.delay

/**
 * PHONIX Screen 3 — Active Call UI (faithful native implementation of phonix_active_call.html).
 */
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
    onCycleStyle: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    previewElapsedSecondsOverride: Long? = null,
    topOverlayContent: (@Composable () -> Unit)? = null,
    bottomOverlayPadding: PaddingValues = PaddingValues(0.dp),
    initialShowKeypad: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    var showDtmfPad by remember { mutableStateOf(initialShowKeypad) }
    LaunchedEffect(initialShowKeypad) {
        if (initialShowKeypad) showDtmfPad = true
    }
    var showAudioDialog by remember { mutableStateOf(false) }
    var elapsedSeconds by remember(call?.id, call?.connectTimeMillis, previewElapsedSecondsOverride) {
        mutableLongStateOf(previewElapsedSecondsOverride ?: 0L)
    }

    // Authentic Telecom connect-time clock (or simulated tick ONLY when previewElapsedSecondsOverride is passed)
    LaunchedEffect(call?.id, call?.status, call?.connectTimeMillis, previewElapsedSecondsOverride) {
        if (previewElapsedSecondsOverride != null) {
            elapsedSeconds = previewElapsedSecondsOverride
            if (call?.status == CallStatus.ACTIVE) {
                while (true) {
                    delay(1000L)
                    elapsedSeconds += 1L
                }
            }
            return@LaunchedEffect
        }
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

    if (call == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .widthIn(max = PhonixDimens.MaxContentWidth),
        ) {
            PhonixSubScreenTopBar(
                title = stringResource(id = R.string.active_call_title),
                onBack = onBack,
            )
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
        }
        return
    }

    val callerTitle = when {
        call.presentationRestricted -> stringResource(id = R.string.call_private_number)
        !call.callerDisplayName.isNullOrBlank() -> call.callerDisplayName
        call.number.isNotBlank() -> call.number
        else -> stringResource(id = R.string.call_unknown_caller)
    }

    val badgeText = if (!call.accountLabel.isNullOrBlank()) {
        stringResource(id = R.string.call_badge_active_sim, call.accountLabel)
    } else {
        stringResource(id = R.string.call_badge_active_default)
    }

    val timerText = if (previewElapsedSecondsOverride != null || call.connectTimeMillis > 0L) {
        T9ContactMatcher.formatDuration(elapsedSeconds)
    } else {
        stringResource(id = R.string.active_call_timer_placeholder)
    }

    val isOnHold = call.status == CallStatus.HOLDING
    val isSpeakerOn = audioState.activeRoute == AudioRoute.SPEAKER
    val isBluetoothOrHeadset = audioState.activeRoute == AudioRoute.BLUETOOTH ||
        audioState.activeRoute == AudioRoute.WIRED_HEADSET
    val avatarSize = if (presentationStyle == CallPresentationStyle.MINIMAL) 64.dp else 96.dp

    StitchCallCanvas(
        presentationStyle = presentationStyle,
        photoUri = call.photoUri,
        previewPortraitRes = call.previewPortraitRes,
        haloIntensity = 0.21f,
        pulsingHalo = false,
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
                        statusText = badgeText,
                        statusDotColor = if (isOnHold) phonixColors.amberGlow else phonixColors.success,
                        presentationStyle = presentationStyle,
                        onCycleStyle = onCycleStyle,
                        onToggleTheme = onToggleTheme,
                        timerText = timerText,
                        statusTestTag = "active_call_status_pill",
                    )
                }

                // Caller Identity + Optional DTMF Keypad
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StitchCallerAvatar(
                        callerName = call.callerDisplayName,
                        photoUri = call.photoUri,
                        previewPortraitRes = call.previewPortraitRes,
                        size = avatarSize,
                        ringActive = !isOnHold,
                        pulsing = false,
                    )

                    val identityBlock: @Composable () -> Unit = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = callerTitle,
                                style = MaterialTheme.typography.headlineLarge,
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("active_call_caller_title"),
                            )
                            if (!call.presentationRestricted &&
                                call.number.isNotBlank() &&
                                call.number != callerTitle
                            ) {
                                Text(
                                    text = call.number,
                                    style = PhonixMonoStyles.callTimer,
                                    color = colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            AnimatedVisibility(visible = isOnHold) {
                                Text(
                                    text = stringResource(id = R.string.call_on_hold_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = phonixColors.amberGlow,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }

                    if (presentationStyle == CallPresentationStyle.MINIMAL) {
                        StitchGlassDock(
                            cornerRadius = 28.dp,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                identityBlock()
                            }
                        }
                    } else {
                        identityBlock()
                    }

                    AnimatedVisibility(visible = showDtmfPad) {
                        StitchInCallDtmfPad(
                            onDigit = onPlayDtmf,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                        )
                    }
                }

                // Bottom 6-Button Stitch Control Dock + End Call
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    val controlsGrid: @Composable () -> Unit = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                    enabled = call.canMute || call.status == CallStatus.ACTIVE,
                                    testTag = "active_call_mute_button",
                                    onClick = onToggleMute,
                                )
                                StitchControlTile(
                                    icon = Icons.Outlined.Dialpad,
                                    label = stringResource(id = R.string.active_call_control_keypad),
                                    active = showDtmfPad,
                                    enabled = true,
                                    testTag = "active_call_keypad_button",
                                    onClick = { showDtmfPad = !showDtmfPad },
                                )
                                StitchControlTile(
                                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                                    label = stringResource(id = R.string.active_call_control_speaker),
                                    active = isSpeakerOn,
                                    enabled = AudioRoute.SPEAKER in audioState.supportedRoutes,
                                    testTag = "active_call_speaker_button",
                                    onClick = {
                                        val next = AudioRouteController.resolveSpeakerToggleTarget(audioState)
                                        onSelectAudioRoute(next)
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                StitchControlTile(
                                    icon = when (audioState.activeRoute) {
                                        AudioRoute.WIRED_HEADSET -> Icons.Outlined.HeadsetMic
                                        else -> Icons.Outlined.BluetoothAudio
                                    },
                                    label = stringResource(id = R.string.audio_route_bluetooth),
                                    active = isBluetoothOrHeadset,
                                    enabled = audioState.supportedRoutes.size > 1,
                                    testTag = "active_call_audio_route_button",
                                    onClick = { showAudioDialog = true },
                                )
                                StitchControlTile(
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
                                StitchControlTile(
                                    icon = Icons.Outlined.AddIcCall,
                                    label = stringResource(id = R.string.active_call_control_add),
                                    active = false,
                                    enabled = true,
                                    testTag = "active_call_add_button",
                                    onClick = onAddCall,
                                )
                            }
                        }
                    }

                    if (presentationStyle == CallPresentationStyle.MINIMAL) {
                        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                            controlsGrid()
                        }
                    } else {
                        StitchGlassDock(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 28.dp,
                            contentPadding = PaddingValues(16.dp),
                        ) {
                            controlsGrid()
                        }
                    }

                    StitchEndCallButton(
                        contentDescription = stringResource(id = R.string.active_call_end),
                        onClick = onEndCall,
                        testTag = "active_call_end_button",
                    )
                }
            }
        }
    }

    if (showAudioDialog) {
        StitchAudioRouteDialog(
            audioState = audioState,
            onSelectRoute = onSelectAudioRoute,
            onDismiss = { showAudioDialog = false },
        )
    }
}
