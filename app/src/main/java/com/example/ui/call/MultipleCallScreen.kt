package com.example.ui.call

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.SwapCalls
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CallPresentationStyle
import com.example.telecom.ActiveCallModel
import com.example.telecom.AudioRoute
import com.example.telecom.AudioRouteController
import com.example.telecom.CallAudioSnapshot
import com.example.telecom.CallStatus
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens
import kotlinx.coroutines.delay

/**
 * PHONIX Stitch Multiple Call UI — Screen 5 of 7.
 * Shows an active line glass card and a held line glass card with Swap Calls, Merge,
 * collapsible DTMF keypad, and the Stitch 3x2 audio/call glass control dock.
 */
@Composable
fun MultipleCallScreen(
    primaryCall: ActiveCallModel,
    secondaryCall: ActiveCallModel,
    audioState: CallAudioSnapshot,
    presentationStyle: CallPresentationStyle,
    onSwapCalls: () -> Unit,
    onMergeCalls: () -> Unit,
    onToggleMute: () -> Unit,
    onSelectAudioRoute: (AudioRoute) -> Unit,
    onToggleHold: () -> Unit,
    onPlayDtmf: (Char) -> Unit,
    onAddCall: () -> Unit,
    onEndActiveCall: () -> Unit,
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

    var elapsedSeconds by remember(primaryCall.id, primaryCall.connectTimeMillis, fixedElapsedSeconds) {
        mutableLongStateOf(
            fixedElapsedSeconds ?: if (primaryCall.connectTimeMillis > 0L) {
                ((System.currentTimeMillis() - primaryCall.connectTimeMillis) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            },
        )
    }

    LaunchedEffect(primaryCall.id, primaryCall.connectTimeMillis, fixedElapsedSeconds) {
        if (fixedElapsedSeconds != null) {
            elapsedSeconds = fixedElapsedSeconds
            return@LaunchedEffect
        }
        while (primaryCall.connectTimeMillis > 0L) {
            elapsedSeconds = ((System.currentTimeMillis() - primaryCall.connectTimeMillis) / 1000L)
                .coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val primaryName = resolveMultipleCallerTitle(primaryCall)
    val secondaryName = resolveMultipleCallerTitle(secondaryCall)
    val primaryNumber = if (primaryCall.presentationRestricted) {
        stringResource(id = R.string.call_unknown_caller)
    } else {
        primaryCall.number
    }
    val secondaryNumber = if (secondaryCall.presentationRestricted) {
        stringResource(id = R.string.call_unknown_caller)
    } else {
        secondaryCall.number
    }
    val primaryOnHold = primaryCall.status == CallStatus.HOLDING

    StitchCallCanvas(
        presentationStyle = presentationStyle,
        photoUri = primaryCall.photoUri,
        previewPortraitRes = primaryCall.previewPortraitRes,
        haloIntensity = 0.22f,
        pulsingHalo = false,
        modifier = modifier.testTag("multiple_call_screen"),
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
            // Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                topOverlayContent?.invoke()
                StitchCallTopBar(
                    statusText = stringResource(id = R.string.call_badge_multiple),
                    statusDotColor = phonixColors.success,
                    presentationStyle = presentationStyle,
                    onCycleStyle = onCycleStyle,
                    onToggleTheme = onToggleTheme,
                    timerText = formatCallElapsed(elapsedSeconds),
                    statusTestTag = "multiple_call_status_pill",
                )
            }

            // Active & Held Caller Cards + Dual-Line Swap/Merge Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Active Primary Line Card
                StitchGlassDock(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("multiple_call_primary_card"),
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        StitchCallerAvatar(
                            callerName = primaryName,
                            photoUri = primaryCall.photoUri,
                            previewPortraitRes = primaryCall.previewPortraitRes,
                            size = 58.dp,
                            ringActive = !primaryOnHold,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (primaryOnHold) phonixColors.amberGlow else phonixColors.success,
                                        ),
                                )
                                Text(
                                    text = stringResource(
                                        id = if (primaryOnHold) {
                                            R.string.call_held_line_badge
                                        } else {
                                            R.string.call_active_line_badge
                                        },
                                    ),
                                    style = PhonixMonoStyles.badge,
                                    color = if (primaryOnHold) phonixColors.amberGlow else phonixColors.success,
                                )
                                primaryCall.accountLabel?.takeIf { it.isNotBlank() }?.let { sim ->
                                    Text(
                                        text = "· $sim",
                                        style = PhonixMonoStyles.badge,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = primaryName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (primaryNumber.isNotBlank() && primaryNumber != primaryName) {
                                Text(
                                    text = primaryNumber,
                                    style = PhonixMonoStyles.callTimer,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Held Secondary Line Card
                StitchGlassDock(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("multiple_call_secondary_card"),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StitchCallerAvatar(
                            callerName = secondaryName,
                            photoUri = secondaryCall.photoUri,
                            previewPortraitRes = secondaryCall.previewPortraitRes,
                            size = 46.dp,
                            ringActive = false,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = phonixColors.amberGlow.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, phonixColors.amberGlow.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.call_held_line_badge),
                                    style = PhonixMonoStyles.badge,
                                    color = if (phonixColors.isDark) phonixColors.amberBright else colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = secondaryName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (secondaryNumber.isNotBlank() && secondaryNumber != secondaryName) {
                                Text(
                                    text = secondaryNumber,
                                    style = PhonixMonoStyles.badge,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Surface(
                            onClick = onSwapCalls,
                            shape = CircleShape,
                            color = phonixColors.amberGlow.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, phonixColors.amberGlow.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .sizeIn(minHeight = 40.dp)
                                .testTag("multiple_call_resume_held_button"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(id = R.string.multiple_call_tap_to_resume),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (phonixColors.isDark) phonixColors.amberBright else colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                // Dual-line Swap & Merge Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DualLineActionChip(
                        icon = Icons.Rounded.SwapCalls,
                        label = stringResource(id = R.string.multiple_call_swap),
                        enabled = true,
                        testTag = "multiple_call_swap_button",
                        onClick = onSwapCalls,
                        modifier = Modifier.weight(1f),
                    )
                    DualLineActionChip(
                        icon = Icons.Rounded.CallMerge,
                        label = stringResource(id = R.string.multiple_call_merge),
                        enabled = primaryCall.canMerge || secondaryCall.canMerge,
                        testTag = "multiple_call_merge_button",
                        onClick = onMergeCalls,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Collapsible DTMF + 3x2 Stitch Control Dock + End Call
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
                                enabled = primaryCall.canMute || primaryCall.status == CallStatus.ACTIVE,
                                testTag = "multiple_call_mute_button",
                                onClick = onToggleMute,
                                modifier = Modifier.weight(1f),
                            )
                            StitchControlTile(
                                icon = Icons.Outlined.Dialpad,
                                label = stringResource(id = R.string.active_call_control_keypad),
                                active = showKeypad,
                                enabled = true,
                                testTag = "multiple_call_keypad_button",
                                onClick = { showKeypad = !showKeypad },
                                modifier = Modifier.weight(1f),
                            )
                            StitchControlTile(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                label = stringResource(id = R.string.active_call_control_speaker),
                                active = isSpeaker,
                                enabled = AudioRoute.SPEAKER in audioState.supportedRoutes,
                                testTag = "multiple_call_speaker_button",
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
                                testTag = "multiple_call_audio_route_button",
                                onClick = { showAudioDialog = true },
                                modifier = Modifier.weight(1f),
                            )
                            StitchControlTile(
                                icon = if (primaryOnHold) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                label = stringResource(
                                    id = if (primaryOnHold) {
                                        R.string.active_call_control_resume
                                    } else {
                                        R.string.active_call_control_hold
                                    },
                                ),
                                active = primaryOnHold,
                                enabled = primaryCall.canHold,
                                testTag = "multiple_call_hold_button",
                                onClick = onToggleHold,
                                modifier = Modifier.weight(1f),
                            )
                            StitchControlTile(
                                icon = Icons.Outlined.AddIcCall,
                                label = stringResource(id = R.string.active_call_control_add),
                                active = false,
                                enabled = true,
                                testTag = "multiple_call_add_call_button",
                                onClick = onAddCall,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                StitchEndCallButton(
                    contentDescription = stringResource(id = R.string.active_call_end),
                    onClick = onEndActiveCall,
                    testTag = "multiple_call_end_button",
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
private fun DualLineActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    Surface(
        modifier = modifier
            .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .testTag(testTag),
        shape = CircleShape,
        color = if (phonixColors.isDark) {
            colorScheme.surfaceContainerHigh.copy(alpha = if (enabled) 0.88f else 0.45f)
        } else {
            colorScheme.surfaceContainer.copy(alpha = if (enabled) 0.92f else 0.50f)
        },
        border = BorderStroke(
            1.dp,
            if (enabled) phonixColors.amberGlow.copy(alpha = 0.40f) else colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) {
                    if (phonixColors.isDark) phonixColors.amberBright else colorScheme.primary
                } else {
                    colorScheme.onSurfaceVariant.copy(alpha = 0.40f)
                },
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "  $label",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) {
                    colorScheme.onSurface
                } else {
                    colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun resolveMultipleCallerTitle(call: ActiveCallModel): String = when {
    call.presentationRestricted -> stringResource(id = R.string.call_unknown_caller)
    !call.callerDisplayName.isNullOrBlank() -> call.callerDisplayName
    call.number.isNotBlank() -> call.number
    else -> stringResource(id = R.string.call_unknown_caller)
}
