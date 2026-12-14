package com.example.ui.callpreview

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CallPresentationStyle
import com.example.domain.model.PhonixThemeMode
import com.example.ui.activecall.ActiveCallScreen
import com.example.ui.call.CallEndedScreen
import com.example.ui.call.CallWaitingScreen
import com.example.ui.call.ConferenceCallScreen
import com.example.ui.call.MultipleCallScreen
import com.example.ui.incoming.IncomingCallScreen
import com.example.ui.outgoing.OutgoingCallScreen
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens
import kotlinx.coroutines.delay

/**
 * Interactive DEMO Preview Studio for all 7 PHONIX Stitch Call UI screens.
 * Accessible from Settings -> PHONIX UI Studio -> Call Screen Preview.
 * Uses strictly simulated demo contacts & states and NEVER triggers real Android Telecom calls.
 */
@Composable
fun CallScreenPreviewStudio(
    themeMode: PhonixThemeMode,
    presentationStyle: CallPresentationStyle,
    onToggleTheme: () -> Unit,
    onSelectPresentationStyle: (CallPresentationStyle) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)

    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    var session by remember { mutableStateOf(CallPreviewSessionState()) }
    var showStudioDock by rememberSaveable { mutableStateOf(true) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2200L)
            toastMessage = null
        }
    }

    val notifyDemoAction: (String) -> Unit = { actionLabel ->
        toastMessage = context.getString(R.string.preview_simulated_action_notice, actionLabel)
    }

    val cycleStyle: () -> Unit = {
        val styles = CallPresentationStyle.entries
        val next = styles[(styles.indexOf(presentationStyle) + 1) % styles.size]
        onSelectPresentationStyle(next)
    }

    val demoTopRibbon: @Composable () -> Unit = {
        DemoModeRibbon(
            showStudioDock = showStudioDock,
            onToggleDock = { showStudioDock = !showStudioDock },
            onExit = onExit,
        )
    }

    val bottomPadding = if (showStudioDock) PaddingValues(bottom = 104.dp) else PaddingValues(0.dp)
    val audioSnapshot = session.audioSnapshot()

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("call_screen_preview_studio"),
    ) {
        when (session.currentScreen) {
            CallPreviewScreenType.INCOMING -> {
                IncomingCallScreen(
                    call = CallPreviewDemoData.incomingCall(),
                    presentationStyle = presentationStyle,
                    onAnswer = {
                        session = session.answerIncoming()
                        notifyDemoAction(context.getString(R.string.incoming_call_action_answer))
                    },
                    onDecline = {
                        session = session.endCall(
                            reason = context.getString(R.string.incoming_call_action_decline),
                            durationSeconds = 0L,
                        )
                        notifyDemoAction(context.getString(R.string.incoming_call_action_decline))
                    },
                    onDeclineWithMessage = {
                        session = session.endCall(
                            reason = context.getString(R.string.preview_action_message_sent),
                            durationSeconds = 0L,
                        )
                        notifyDemoAction(context.getString(R.string.preview_action_message_sent))
                    },
                    onRemind = {
                        notifyDemoAction(context.getString(R.string.call_remind_feedback))
                    },
                    onCycleStyle = cycleStyle,
                    onToggleTheme = onToggleTheme,
                    onBack = onExit,
                    topOverlayContent = demoTopRibbon,
                    bottomOverlayPadding = bottomPadding,
                )
            }

            CallPreviewScreenType.OUTGOING -> {
                OutgoingCallScreen(
                    call = CallPreviewDemoData.outgoingCall(session.outgoingSimLabel),
                    audioState = audioSnapshot,
                    availableAccounts = CallPreviewDemoData.demoAccounts,
                    onSelectAccount = { id ->
                        val sim = CallPreviewDemoData.demoAccounts.firstOrNull { it.id == id }?.label
                            ?: session.outgoingSimLabel
                        session = session.copy(outgoingSimLabel = sim)
                        notifyDemoAction(sim)
                    },
                    onToggleMute = {
                        session = session.toggleMute()
                        notifyDemoAction(context.getString(R.string.active_call_control_mute))
                    },
                    onToggleSpeaker = {
                        session = session.toggleSpeaker()
                        notifyDemoAction(context.getString(R.string.active_call_control_speaker))
                    },
                    onPlayDtmf = { digit ->
                        notifyDemoAction(context.getString(R.string.preview_action_dtmf_tone, digit.toString()))
                    },
                    onEndCall = {
                        session = session.endCall(
                            reason = context.getString(R.string.call_ended_reason_default),
                            durationSeconds = 0L,
                        )
                    },
                    onBack = onExit,
                    presentationStyle = presentationStyle,
                    onCycleStyle = cycleStyle,
                    onToggleTheme = onToggleTheme,
                    onPreviewConnectNow = {
                        session = session.connectOutgoingNow()
                        notifyDemoAction(context.getString(R.string.call_action_connect_now))
                    },
                    topOverlayContent = demoTopRibbon,
                    bottomOverlayPadding = bottomPadding,
                )
            }

            CallPreviewScreenType.ACTIVE -> {
                ActiveCallScreen(
                    call = CallPreviewDemoData.activeCall(session),
                    secondaryCall = null,
                    audioState = audioSnapshot,
                    presentationStyle = presentationStyle,
                    onToggleMute = {
                        session = session.toggleMute()
                        notifyDemoAction(context.getString(R.string.active_call_control_mute))
                    },
                    onSelectAudioRoute = { route ->
                        session = session.selectAudioRoute(route)
                        notifyDemoAction(route.name)
                    },
                    onToggleHold = {
                        session = session.toggleHold()
                        notifyDemoAction(context.getString(R.string.active_call_control_hold))
                    },
                    onSwapCalls = {
                        session = session.selectScreen(CallPreviewScreenType.MULTIPLE_CALLS)
                    },
                    onMergeCalls = {
                        session = session.mergeToConference()
                    },
                    onPlayDtmf = { digit ->
                        notifyDemoAction(context.getString(R.string.preview_action_dtmf_tone, digit.toString()))
                    },
                    onAddCall = {
                        session = session.selectScreen(CallPreviewScreenType.MULTIPLE_CALLS)
                        notifyDemoAction(context.getString(R.string.preview_action_add_call))
                    },
                    onEndCall = {
                        session = session.endCall(
                            reason = context.getString(R.string.call_ended_reason_default),
                            durationSeconds = 264L,
                        )
                    },
                    onBack = onExit,
                    onCycleStyle = cycleStyle,
                    onToggleTheme = onToggleTheme,
                    previewElapsedSecondsOverride = 264L,
                    topOverlayContent = demoTopRibbon,
                    bottomOverlayPadding = bottomPadding,
                )
            }

            CallPreviewScreenType.CALL_WAITING -> {
                CallWaitingScreen(
                    currentCall = CallPreviewDemoData.activeCall(session),
                    waitingCall = CallPreviewDemoData.waitingIncomingCall(),
                    presentationStyle = presentationStyle,
                    onHoldAndAnswer = {
                        session = session.holdAndAnswerWaiting()
                        notifyDemoAction(context.getString(R.string.call_waiting_hold_answer))
                    },
                    onEndCurrentAndAnswer = {
                        session = session.endCurrentAndAnswerWaiting()
                        notifyDemoAction(context.getString(R.string.call_waiting_end_answer))
                    },
                    onDeclineWaiting = {
                        session = session.selectScreen(CallPreviewScreenType.ACTIVE)
                        notifyDemoAction(context.getString(R.string.incoming_call_action_decline))
                    },
                    onCycleStyle = cycleStyle,
                    onToggleTheme = onToggleTheme,
                    fixedCurrentElapsedSeconds = 264L,
                    topOverlayContent = demoTopRibbon,
                    bottomOverlayPadding = bottomPadding,
                )
            }

            CallPreviewScreenType.MULTIPLE_CALLS -> {
                val (primary, secondary) = CallPreviewDemoData.multipleCallPair(session)
                MultipleCallScreen(
                    primaryCall = primary,
                    secondaryCall = secondary,
                    audioState = audioSnapshot,
                    presentationStyle = presentationStyle,
                    onSwapCalls = {
                        session = session.swapLines()
                        notifyDemoAction(context.getString(R.string.multiple_call_swap))
                    },
                    onMergeCalls = {
                        session = session.mergeToConference()
                        notifyDemoAction(context.getString(R.string.multiple_call_merge))
                    },
                    onToggleMute = {
                        session = session.toggleMute()
                        notifyDemoAction(context.getString(R.string.active_call_control_mute))
                    },
                    onSelectAudioRoute = { route ->
                        session = session.selectAudioRoute(route)
                        notifyDemoAction(route.name)
                    },
                    onToggleHold = {
                        session = session.toggleHold()
                        notifyDemoAction(context.getString(R.string.active_call_control_hold))
                    },
                    onPlayDtmf = { digit ->
                        notifyDemoAction(context.getString(R.string.preview_action_dtmf_tone, digit.toString()))
                    },
                    onAddCall = {
                        session = session.mergeToConference()
                        notifyDemoAction(context.getString(R.string.preview_action_add_call))
                    },
                    onEndActiveCall = {
                        session = session.selectScreen(CallPreviewScreenType.ACTIVE)
                        notifyDemoAction(context.getString(R.string.active_call_end))
                    },
                    onCycleStyle = cycleStyle,
                    onToggleTheme = onToggleTheme,
                    fixedElapsedSeconds = 192L,
                    topOverlayContent = demoTopRibbon,
                    bottomOverlayPadding = bottomPadding,
                )
            }

            CallPreviewScreenType.CONFERENCE -> {
                ConferenceCallScreen(
                    conferenceCall = CallPreviewDemoData.conferenceCall(session),
                    audioState = audioSnapshot,
                    presentationStyle = presentationStyle,
                    onSeparateParticipant = { id ->
                        session = session.separateParticipant(id)
                        notifyDemoAction(context.getString(R.string.conference_action_separate))
                    },
                    onDisconnectParticipant = { id ->
                        session = session.removeParticipant(id)
                        notifyDemoAction(context.getString(R.string.conference_action_remove))
                    },
                    onToggleMute = {
                        session = session.toggleMute()
                        notifyDemoAction(context.getString(R.string.active_call_control_mute))
                    },
                    onSelectAudioRoute = { route ->
                        session = session.selectAudioRoute(route)
                        notifyDemoAction(route.name)
                    },
                    onToggleHold = {
                        session = session.toggleHold()
                        notifyDemoAction(context.getString(R.string.active_call_control_hold))
                    },
                    onPlayDtmf = { digit ->
                        notifyDemoAction(context.getString(R.string.preview_action_dtmf_tone, digit.toString()))
                    },
                    onAddCall = {
                        session = session.copy(
                            conferenceParticipants = CallPreviewDemoData.defaultConferenceParticipants,
                        )
                        notifyDemoAction(context.getString(R.string.preview_action_add_call))
                    },
                    onEndConference = {
                        session = session.endCall(
                            reason = context.getString(R.string.conference_end_all),
                            durationSeconds = 512L,
                        )
                    },
                    onCycleStyle = cycleStyle,
                    onToggleTheme = onToggleTheme,
                    fixedElapsedSeconds = 512L,
                    topOverlayContent = demoTopRibbon,
                    bottomOverlayPadding = bottomPadding,
                )
            }

            CallPreviewScreenType.CALL_ENDED -> {
                CallEndedScreen(
                    summary = session.endedSummary,
                    presentationStyle = presentationStyle,
                    onCallBack = {
                        session = session.callBackFromEnded()
                        notifyDemoAction(context.getString(R.string.call_ended_action_callback))
                    },
                    onSendMessage = {
                        notifyDemoAction(context.getString(R.string.preview_action_message_sent))
                    },
                    onOpenContact = {
                        notifyDemoAction(context.getString(R.string.preview_action_contact_opened))
                    },
                    onDone = onExit,
                    onCycleStyle = cycleStyle,
                    onToggleTheme = onToggleTheme,
                    topOverlayContent = demoTopRibbon,
                    bottomOverlayPadding = bottomPadding,
                )
            }
        }

        // Floating DEMO feedback toast + Bottom 7-Screen Studio Switcher Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = PhonixDimens.MaxContentWidth)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.inverseSurface.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier.testTag("preview_demo_toast"),
                ) {
                    Text(
                        text = toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.inverseOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }

            AnimatedVisibility(
                visible = showStudioDock,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preview_studio_switcher_dock"),
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surfaceContainer.copy(alpha = if (phonixColors.isDark) 0.94f else 0.96f),
                    border = BorderStroke(1.dp, phonixColors.amberGlow.copy(alpha = 0.40f)),
                    shadowElevation = 10.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StudioNavArrow(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(id = R.string.preview_prev_screen),
                            testTag = "preview_prev_button",
                            onClick = { session = session.previousScreen() },
                        )

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CallPreviewScreenType.entries.forEach { screenType ->
                                val selected = screenType == session.currentScreen
                                Surface(
                                    onClick = { session = session.selectScreen(screenType) },
                                    shape = CircleShape,
                                    color = if (selected) {
                                        phonixColors.amberGlow
                                    } else {
                                        colorScheme.surfaceContainerHigh
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) phonixColors.amberBright else colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .sizeIn(minHeight = 36.dp)
                                        .testTag("preview_tab_${screenType.name.lowercase()}"),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(id = screenType.labelRes()),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (selected) Color(0xFF280D00) else colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        StudioNavArrow(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(id = R.string.preview_next_screen),
                            testTag = "preview_next_button",
                            onClick = { session = session.nextScreen() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoModeRibbon(
    showStudioDock: Boolean,
    onToggleDock: () -> Unit,
    onExit: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("preview_demo_banner"),
        shape = CircleShape,
        color = Color(0xFF241B47).copy(alpha = if (phonixColors.isDark) 0.92f else 0.95f),
        border = BorderStroke(1.dp, phonixColors.amberGlow.copy(alpha = 0.70f)),
        shadowElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(phonixColors.amberGlow),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Science,
                        contentDescription = null,
                        tint = Color(0xFF241B47),
                        modifier = Modifier.size(14.dp),
                    )
                }
                Text(
                    text = stringResource(id = R.string.preview_demo_banner),
                    style = PhonixMonoStyles.badge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    onClick = onToggleDock,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.testTag("preview_toggle_dock_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (showStudioDock) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(
                                id = if (showStudioDock) R.string.preview_controls_hide else R.string.preview_controls_show,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }

                Surface(
                    onClick = onExit,
                    shape = CircleShape,
                    color = phonixColors.amberGlow,
                    modifier = Modifier.testTag("preview_exit_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(id = R.string.preview_exit),
                            tint = Color(0xFF280D00),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(id = R.string.preview_exit),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF280D00),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioNavArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}

@StringRes
fun CallPreviewScreenType.labelRes(): Int = when (this) {
    CallPreviewScreenType.INCOMING -> R.string.preview_screen_incoming
    CallPreviewScreenType.OUTGOING -> R.string.preview_screen_outgoing
    CallPreviewScreenType.ACTIVE -> R.string.preview_screen_active
    CallPreviewScreenType.CALL_WAITING -> R.string.preview_screen_waiting
    CallPreviewScreenType.MULTIPLE_CALLS -> R.string.preview_screen_multiple
    CallPreviewScreenType.CONFERENCE -> R.string.preview_screen_conference
    CallPreviewScreenType.CALL_ENDED -> R.string.preview_screen_ended
}
