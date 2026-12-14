package com.example.ui.call

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhoneForwarded
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.CallPresentationStyle
import com.example.telecom.ActiveCallModel
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens
import kotlinx.coroutines.delay

/**
 * PHONIX Stitch Call Waiting UI — Screen 4 of 7.
 * Displays the current live line in a top glass context strip while highlighting the
 * incoming second call with pulsing amber aura and Hold & Answer / End & Answer / Decline controls.
 */
@Composable
fun CallWaitingScreen(
    currentCall: ActiveCallModel,
    waitingCall: ActiveCallModel,
    presentationStyle: CallPresentationStyle,
    onHoldAndAnswer: () -> Unit,
    onEndCurrentAndAnswer: () -> Unit,
    onDeclineWaiting: () -> Unit,
    onCycleStyle: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    fixedCurrentElapsedSeconds: Long? = null,
    topOverlayContent: (@Composable () -> Unit)? = null,
    bottomOverlayPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    var currentElapsedSeconds by remember(currentCall.id, currentCall.connectTimeMillis, fixedCurrentElapsedSeconds) {
        mutableLongStateOf(
            fixedCurrentElapsedSeconds ?: if (currentCall.connectTimeMillis > 0L) {
                ((System.currentTimeMillis() - currentCall.connectTimeMillis) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            },
        )
    }

    LaunchedEffect(currentCall.id, currentCall.connectTimeMillis, fixedCurrentElapsedSeconds) {
        if (fixedCurrentElapsedSeconds != null) {
            currentElapsedSeconds = fixedCurrentElapsedSeconds
            return@LaunchedEffect
        }
        while (currentCall.connectTimeMillis > 0L) {
            currentElapsedSeconds = ((System.currentTimeMillis() - currentCall.connectTimeMillis) / 1000L)
                .coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val currentName = when {
        currentCall.presentationRestricted -> stringResource(id = R.string.call_unknown_caller)
        !currentCall.callerDisplayName.isNullOrBlank() -> currentCall.callerDisplayName
        currentCall.number.isNotBlank() -> currentCall.number
        else -> stringResource(id = R.string.call_unknown_caller)
    }
    val waitingName = when {
        waitingCall.presentationRestricted -> stringResource(id = R.string.call_unknown_caller)
        !waitingCall.callerDisplayName.isNullOrBlank() -> waitingCall.callerDisplayName
        waitingCall.number.isNotBlank() -> waitingCall.number
        else -> stringResource(id = R.string.call_unknown_caller)
    }
    val waitingNumber = if (waitingCall.presentationRestricted) {
        stringResource(id = R.string.call_unknown_caller)
    } else {
        waitingCall.number
    }
    val statusBadge = waitingCall.accountLabel?.takeIf { it.isNotBlank() }?.let { sim ->
        stringResource(id = R.string.call_badge_waiting_sim, sim)
    } ?: stringResource(id = R.string.call_badge_waiting)

    StitchCallCanvas(
        presentationStyle = presentationStyle,
        photoUri = waitingCall.photoUri,
        previewPortraitRes = waitingCall.previewPortraitRes,
        haloIntensity = 0.28f,
        pulsingHalo = true,
        modifier = modifier.testTag("call_waiting_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .padding(bottomOverlayPadding)
                .widthIn(max = PhonixDimens.MaxContentWidth)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar + Current Call context strip
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                topOverlayContent?.invoke()
                StitchCallTopBar(
                    statusText = statusBadge,
                    statusDotColor = phonixColors.amberGlow,
                    presentationStyle = presentationStyle,
                    onCycleStyle = onCycleStyle,
                    onToggleTheme = onToggleTheme,
                    statusTestTag = "call_waiting_status_pill",
                )

                // Current active line frosted strip
                StitchGlassDock(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("call_waiting_current_line_card"),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StitchCallerAvatar(
                            callerName = currentName,
                            photoUri = currentCall.photoUri,
                            previewPortraitRes = currentCall.previewPortraitRes,
                            size = 40.dp,
                            ringActive = false,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(phonixColors.success),
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.call_waiting_current_line,
                                        stringResource(id = R.string.call_active_line_badge),
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = phonixColors.success.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, phonixColors.success.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = formatCallElapsed(currentElapsedSeconds),
                                style = PhonixMonoStyles.badge,
                                color = phonixColors.success,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Center hero incoming waiting caller
            Column(
                modifier = Modifier.padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StitchCallerAvatar(
                    callerName = waitingName,
                    photoUri = waitingCall.photoUri,
                    previewPortraitRes = waitingCall.previewPortraitRes,
                    size = if (presentationStyle == CallPresentationStyle.MINIMAL) 88.dp else 116.dp,
                    ringActive = true,
                    pulsing = true,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = waitingName,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("call_waiting_caller_name"),
                )

                if (waitingNumber.isNotBlank() && waitingNumber != waitingName) {
                    Text(
                        text = waitingNumber,
                        style = PhonixMonoStyles.callTimer.copy(fontSize = 15.sp),
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                Text(
                    text = stringResource(id = R.string.call_waiting_incoming_label),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = if (phonixColors.isDark) phonixColors.amberBright else colorScheme.primary,
                    textAlign = TextAlign.Center,
                )
            }

            // Bottom action cluster: End & Answer pill + Decline / Hold & Answer ringed buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                StitchActionPill(
                    icon = Icons.Rounded.PhoneForwarded,
                    label = stringResource(id = R.string.call_waiting_end_answer),
                    onClick = onEndCurrentAndAnswer,
                    testTag = "call_waiting_end_answer_button",
                    accentTint = phonixColors.danger,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StitchEndCallButton(
                        contentDescription = stringResource(id = R.string.incoming_call_action_decline),
                        onClick = onDeclineWaiting,
                        testTag = "call_waiting_decline_button",
                        label = stringResource(id = R.string.incoming_call_action_decline),
                    )
                    StitchAnswerCallButton(
                        contentDescription = stringResource(id = R.string.call_waiting_hold_answer),
                        onClick = onHoldAndAnswer,
                        testTag = "call_waiting_hold_answer_button",
                        label = stringResource(id = R.string.call_waiting_hold_answer),
                    )
                }
            }
        }
    }
}

internal fun formatCallElapsed(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return if (hours > 0L) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
    }
}
