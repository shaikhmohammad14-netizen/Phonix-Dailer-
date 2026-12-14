package com.example.ui.call

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AddIcCall
import androidx.compose.material.icons.outlined.BluetoothAudio
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CallPresentationStyle
import com.example.telecom.ActiveCallModel
import com.example.telecom.AudioRoute
import com.example.telecom.AudioRouteController
import com.example.telecom.CallAudioSnapshot
import com.example.telecom.CallStatus
import com.example.telecom.ConferenceParticipant
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens
import kotlinx.coroutines.delay

/**
 * PHONIX Stitch Conference Call UI — Screen 6 of 7.
 * Displays overlapping ringed participant avatars, a frosted Participants glass panel with
 * authentic Telecom Separate / Remove controls, collapsible DTMF keypad, and Stitch 3x2 dock.
 */
@Composable
fun ConferenceCallScreen(
    conferenceCall: ActiveCallModel,
    audioState: CallAudioSnapshot,
    presentationStyle: CallPresentationStyle,
    onSeparateParticipant: (String) -> Unit,
    onDisconnectParticipant: (String) -> Unit,
    onToggleMute: () -> Unit,
    onSelectAudioRoute: (AudioRoute) -> Unit,
    onToggleHold: () -> Unit,
    onPlayDtmf: (Char) -> Unit,
    onAddCall: () -> Unit,
    onEndConference: () -> Unit,
    onCycleStyle: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    fixedElapsedSeconds: Long? = null,
    topOverlayContent: (@Composable () -> Unit)? = null,
    bottomOverlayPadding: PaddingValues = PaddingValues(0.dp),
    initialShowKeypad: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    var showKeypad by rememberSaveable { mutableStateOf(initialShowKeypad) }
    LaunchedEffect(initialShowKeypad) {
        if (initialShowKeypad) showKeypad = true
    }
    var showAudioDialog by rememberSaveable { mutableStateOf(false) }

    var elapsedSeconds by remember(conferenceCall.id, conferenceCall.connectTimeMillis, fixedElapsedSeconds) {
        mutableLongStateOf(
            fixedElapsedSeconds ?: if (conferenceCall.connectTimeMillis > 0L) {
                ((System.currentTimeMillis() - conferenceCall.connectTimeMillis) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            },
        )
    }

    LaunchedEffect(conferenceCall.id, conferenceCall.connectTimeMillis, fixedElapsedSeconds) {
        if (fixedElapsedSeconds != null) {
            elapsedSeconds = fixedElapsedSeconds
            return@LaunchedEffect
        }
        while (conferenceCall.connectTimeMillis > 0L) {
            elapsedSeconds = ((System.currentTimeMillis() - conferenceCall.connectTimeMillis) / 1000L)
                .coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val participants = conferenceCall.conferenceParticipants
    val participantCount = participants.size.coerceAtLeast(2)
    val leadParticipant = participants.firstOrNull()
    val onHold = conferenceCall.status == CallStatus.HOLDING

    StitchCallCanvas(
        presentationStyle = presentationStyle,
        photoUri = leadParticipant?.photoUri ?: conferenceCall.photoUri,
        previewPortraitRes = leadParticipant?.previewPortraitRes ?: conferenceCall.previewPortraitRes,
        haloIntensity = 0.24f,
        pulsingHalo = false,
        modifier = modifier.testTag("conference_call_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .padding(bottomOverlayPadding)
                .widthIn(max = PhonixDimens.MaxContentWidth)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                topOverlayContent?.invoke()
                StitchCallTopBar(
                    statusText = stringResource(id = R.string.call_badge_conference, participantCount),
                    statusDotColor = if (onHold) phonixColors.amberGlow else phonixColors.success,
                    presentationStyle = presentationStyle,
                    onCycleStyle = onCycleStyle,
                    onToggleTheme = onToggleTheme,
                    timerText = formatCallElapsed(elapsedSeconds),
                    statusTestTag = "conference_call_status_pill",
                )
            }

            // Overlapping Avatar Cluster + Title + Participants Glass Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ConferenceAvatarCluster(participants = participants)

                Text(
                    text = stringResource(id = R.string.conference_call_title),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(id = R.string.conference_participants_count, participantCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (phonixColors.isDark) phonixColors.amberBright else colorScheme.primary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Participants Frosted Glass Panel
                StitchGlassDock(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("conference_participants_card"),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.conference_participants_header).uppercase(),
                        style = PhonixMonoStyles.badge,
                        color = if (phonixColors.isDark) phonixColors.amberGlow else colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    if (participants.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.conference_participants_count, participantCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    } else {
                        participants.forEachIndexed { index, participant ->
                            ConferenceParticipantRow(
                                participant = participant,
                                onSeparate = { onSeparateParticipant(participant.id) },
                                onRemove = { onDisconnectParticipant(participant.id) },
                            )
                            if (index < participants.lastIndex) {
                                HorizontalDivider(
                                    color = colorScheme.outlineVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible DTMF + 3x2 Stitch Control Dock + End Conference
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AnimatedVisibility(
                    visible = showKeypad,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    StitchInCallDtmfPad(onDigit = onPlayDtmf)
                }

                val isSpeaker = audioState.activeRoute == AudioRoute.SPEAKER
                val isBluetooth = audioState.activeRoute == AudioRoute.BLUETOOTH
                val hasBluetooth = AudioRoute.BLUETOOTH in audioState.supportedRoutes

                StitchGlassDock(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            StitchControlTile(
                                icon = if (audioState.isMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                                label = stringResource(id = R.string.active_call_control_mute),
                                active = audioState.isMuted,
                                enabled = conferenceCall.canMute || conferenceCall.status == CallStatus.ACTIVE,
                                testTag = "conference_mute_button",
                                onClick = onToggleMute,
                                modifier = Modifier.weight(1f),
                            )
                            StitchControlTile(
                                icon = Icons.Outlined.Dialpad,
                                label = stringResource(id = R.string.active_call_control_keypad),
                                active = showKeypad,
                                enabled = true,
                                testTag = "conference_keypad_button",
                                onClick = { showKeypad = !showKeypad },
                                modifier = Modifier.weight(1f),
                            )
                            StitchControlTile(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                label = stringResource(id = R.string.active_call_control_speaker),
                                active = isSpeaker,
                                enabled = AudioRoute.SPEAKER in audioState.supportedRoutes,
                                testTag = "conference_speaker_button",
                                onClick = {
                                    onSelectAudioRoute(
                                        AudioRouteController.resolveSpeakerToggleTarget(audioState),
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            StitchControlTile(
                                icon = Icons.Outlined.BluetoothAudio,
                                label = stringResource(id = R.string.audio_route_bluetooth),
                                active = isBluetooth,
                                enabled = hasBluetooth || audioState.supportedRoutes.size > 2,
                                testTag = "conference_audio_route_button",
                                onClick = { showAudioDialog = true },
                                modifier = Modifier.weight(1f),
                            )
                            StitchControlTile(
                                icon = if (onHold) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                label = stringResource(
                                    id = if (onHold) R.string.active_call_control_resume else R.string.active_call_control_hold,
                                ),
                                active = onHold,
                                enabled = conferenceCall.canHold,
                                testTag = "conference_hold_button",
                                onClick = onToggleHold,
                                modifier = Modifier.weight(1f),
                            )
                            StitchControlTile(
                                icon = Icons.Outlined.AddIcCall,
                                label = stringResource(id = R.string.active_call_control_add),
                                active = false,
                                enabled = true,
                                testTag = "conference_add_call_button",
                                onClick = onAddCall,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                StitchEndCallButton(
                    contentDescription = stringResource(id = R.string.conference_end_all),
                    onClick = onEndConference,
                    testTag = "conference_end_button",
                    label = stringResource(id = R.string.conference_end_all),
                )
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

@Composable
private fun ConferenceAvatarCluster(participants: List<ConferenceParticipant>) {
    val visible = participants.take(3)
    if (visible.isEmpty()) {
        StitchCallerAvatar(
            callerName = stringResource(id = R.string.conference_call_title),
            photoUri = null,
            previewPortraitRes = null,
            size = 76.dp,
            ringActive = true,
        )
        return
    }
    Box(
        modifier = Modifier
            .height(92.dp)
            .width((visible.size * 58 + 38).dp),
        contentAlignment = Alignment.Center,
    ) {
        visible.forEachIndexed { index, participant ->
            val centerOffset = (index - (visible.size - 1) / 2f) * 52f
            StitchCallerAvatar(
                callerName = participant.displayName ?: participant.number,
                photoUri = participant.photoUri,
                previewPortraitRes = participant.previewPortraitRes,
                size = if (index == visible.size / 2) 64.dp else 54.dp,
                ringActive = true,
                modifier = Modifier.offset(x = centerOffset.dp),
            )
        }
    }
}

@Composable
private fun ConferenceParticipantRow(
    participant: ConferenceParticipant,
    onSeparate: () -> Unit,
    onRemove: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    val title = participant.displayName?.takeIf { it.isNotBlank() }
        ?: participant.number.takeIf { it.isNotBlank() }
        ?: stringResource(id = R.string.call_unknown_caller)
    val subtitle = participant.number

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StitchCallerAvatar(
            callerName = title,
            photoUri = participant.photoUri,
            previewPortraitRes = participant.previewPortraitRes,
            size = 38.dp,
            ringActive = false,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank() && subtitle != title) {
                Text(
                    text = subtitle,
                    style = PhonixMonoStyles.badge,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (participant.canSeparate) {
            Surface(
                onClick = onSeparate,
                shape = CircleShape,
                color = phonixColors.amberGlow.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, phonixColors.amberGlow.copy(alpha = 0.35f)),
                modifier = Modifier
                    .sizeIn(minWidth = 40.dp, minHeight = 40.dp)
                    .testTag("conference_separate_${participant.id}"),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallSplit,
                            contentDescription = stringResource(id = R.string.conference_action_separate),
                            tint = if (phonixColors.isDark) phonixColors.amberBright else colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(id = R.string.conference_action_separate),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (phonixColors.isDark) phonixColors.amberBright else colorScheme.primary,
                        )
                    }
                }
            }
        }

        if (participant.canDisconnect) {
            Surface(
                onClick = onRemove,
                shape = CircleShape,
                color = phonixColors.danger.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, phonixColors.danger.copy(alpha = 0.35f)),
                modifier = Modifier
                    .size(40.dp)
                    .testTag("conference_remove_${participant.id}"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = stringResource(id = R.string.conference_action_remove),
                        tint = phonixColors.danger,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
