package com.example.ui.call

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.PhonixApplication
import com.example.domain.model.CallPresentationStyle
import com.example.domain.model.PhonixThemeMode
import com.example.domain.model.UserPreferences
import com.example.platform.intents.SystemIntents
import com.example.telecom.AudioRoute
import com.example.telecom.CallController
import com.example.telecom.CallScreenPhase
import com.example.telecom.CallStateMapper
import com.example.telecom.EndedCallSummary
import com.example.ui.activecall.ActiveCallScreen
import com.example.ui.incoming.IncomingCallScreen
import com.example.ui.outgoing.OutgoingCallScreen
import com.example.ui.theme.PhonixTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Dedicated lock-screen and live call host Activity bound exclusively to real Android Telecom calls.
 * Routes all 7 Stitch call interfaces from authentic TelecomCallSnapshot states, manages proximity
 * screen-off during earpiece calls, and preserves call continuity across orientation and Back events.
 */
class CallActivity : ComponentActivity() {

    private var proximityWakeLock: PowerManager.WakeLock? = null
    private val requestedShowDialpad = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLockScreenPresentation()
        enableEdgeToEdge()
        requestedShowDialpad.value = intent?.getBooleanExtra(EXTRA_SHOW_DIALPAD, false) == true

        val app = application as PhonixApplication

        setContent {
            val preferences by app.userPreferencesRepository.userPreferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())
            val snapshot by CallController.snapshot.collectAsStateWithLifecycle()
            val accountsState by app.phoneAccountRepository.state.collectAsStateWithLifecycle()
            val showDialpadFromSystem by requestedShowDialpad
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                app.phoneAccountRepository.refresh()
            }

            val phase = CallStateMapper.resolveCallScreenPhase(snapshot)

            // Pressing Back during a live call moves CallActivity to the background while keeping the call live
            BackHandler(enabled = phase != CallScreenPhase.NONE && phase != CallScreenPhase.CALL_ENDED) {
                moveTaskToBack(true)
            }

            // Keep screen awake during ringing / dialing; use proximity screen-off during active earpiece calls
            LaunchedEffect(phase, snapshot.audioState.activeRoute) {
                val keepAwake = phase == CallScreenPhase.INCOMING ||
                    phase == CallScreenPhase.CALL_WAITING ||
                    phase == CallScreenPhase.OUTGOING
                if (keepAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }

                val isLiveVoicePhase = phase == CallScreenPhase.OUTGOING ||
                    phase == CallScreenPhase.ACTIVE ||
                    phase == CallScreenPhase.MULTIPLE_CALLS ||
                    phase == CallScreenPhase.CONFERENCE
                val useProximity = isLiveVoicePhase && snapshot.audioState.activeRoute == AudioRoute.EARPIECE
                updateProximityWakeLock(useProximity)
            }

            // Finish automatically when there is no active call and no ended summary to display;
            // on CALL_ENDED, keep the summary visible briefly so the user can review or tap Call Back.
            LaunchedEffect(phase, snapshot.endedCallSummary) {
                when (phase) {
                    CallScreenPhase.NONE -> finish()
                    CallScreenPhase.CALL_ENDED -> {
                        delay(ENDED_SUMMARY_AUTO_CLOSE_MS)
                        CallController.clearEndedCallSummary()
                        finish()
                    }
                    else -> Unit
                }
            }

            val toggleTheme: () -> Unit = {
                scope.launch {
                    val next = if (preferences.themeMode == PhonixThemeMode.MIDNIGHT_AMBER) {
                        PhonixThemeMode.CRYSTAL_LIGHT
                    } else {
                        PhonixThemeMode.MIDNIGHT_AMBER
                    }
                    app.userPreferencesRepository.setThemeMode(next)
                }
            }

            val cycleStyle: () -> Unit = {
                scope.launch {
                    val styles = CallPresentationStyle.entries
                    val nextIndex = (styles.indexOf(preferences.callPresentationStyle) + 1) % styles.size
                    app.userPreferencesRepository.setCallPresentationStyle(styles[nextIndex])
                }
            }

            val launchAddCallDialer: () -> Unit = {
                startActivity(
                    Intent(this@CallActivity, MainActivity::class.java).apply {
                        action = Intent.ACTION_DIAL
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }

            PhonixTheme(themeMode = preferences.themeMode) {
                when (phase) {
                    CallScreenPhase.NONE -> Unit

                    CallScreenPhase.INCOMING -> {
                        val incoming = snapshot.primaryCall ?: snapshot.allCalls.firstOrNull()
                        if (incoming != null) {
                            IncomingCallScreen(
                                call = incoming,
                                presentationStyle = preferences.callPresentationStyle,
                                onAnswer = { CallController.answerCall(incoming.id) },
                                onDecline = { CallController.rejectCall(incoming.id) },
                                onDeclineWithMessage = { message ->
                                    CallController.rejectCall(
                                        callId = incoming.id,
                                        rejectWithMessage = true,
                                        message = message,
                                    )
                                },
                                onCycleStyle = cycleStyle,
                                onToggleTheme = toggleTheme,
                                onBack = { moveTaskToBack(true) },
                            )
                        }
                    }

                    CallScreenPhase.OUTGOING -> {
                        val outgoing = snapshot.primaryCall ?: snapshot.allCalls.firstOrNull()
                        if (outgoing != null) {
                            OutgoingCallScreen(
                                call = outgoing,
                                audioState = snapshot.audioState,
                                availableAccounts = accountsState.accounts,
                                onSelectAccount = { accountId ->
                                    app.phoneAccountRepository.getHandleById(accountId)?.let { handle ->
                                        CallController.selectPhoneAccount(handle, callId = outgoing.id)
                                    }
                                },
                                onToggleMute = { CallController.toggleMute() },
                                onToggleSpeaker = { CallController.toggleSpeaker() },
                                onPlayDtmf = { digit -> CallController.playDtmf(digit, outgoing.id) },
                                onEndCall = { CallController.disconnectCall(outgoing.id) },
                                onBack = { moveTaskToBack(true) },
                                presentationStyle = preferences.callPresentationStyle,
                                onCycleStyle = cycleStyle,
                                onToggleTheme = toggleTheme,
                                initialShowKeypad = showDialpadFromSystem,
                            )
                        }
                    }

                    CallScreenPhase.CALL_WAITING -> {
                        val current = snapshot.primaryCall ?: snapshot.allCalls.firstOrNull {
                            CallStateMapper.isOngoingLiveCall(it.status)
                        }
                        val waiting = snapshot.waitingCall ?: snapshot.allCalls.firstOrNull {
                            CallStateMapper.isIncomingState(it.status)
                        }
                        if (current != null && waiting != null) {
                            CallWaitingScreen(
                                currentCall = current,
                                waitingCall = waiting,
                                presentationStyle = preferences.callPresentationStyle,
                                onHoldAndAnswer = { CallController.answerWaitingAndHoldCurrent() },
                                onEndCurrentAndAnswer = { CallController.endCurrentAndAnswerWaiting() },
                                onDeclineWaiting = { CallController.rejectCall(waiting.id) },
                                onCycleStyle = cycleStyle,
                                onToggleTheme = toggleTheme,
                            )
                        }
                    }

                    CallScreenPhase.MULTIPLE_CALLS -> {
                        val primary = snapshot.primaryCall ?: snapshot.allCalls.firstOrNull()
                        val secondary = snapshot.secondaryCall ?: snapshot.allCalls.firstOrNull {
                            it.id != primary?.id
                        }
                        if (primary != null && secondary != null) {
                            MultipleCallScreen(
                                primaryCall = primary,
                                secondaryCall = secondary,
                                audioState = snapshot.audioState,
                                presentationStyle = preferences.callPresentationStyle,
                                onSwapCalls = { CallController.swapCalls() },
                                onMergeCalls = { CallController.mergeCalls() },
                                onToggleMute = { CallController.toggleMute() },
                                onSelectAudioRoute = { route -> CallController.setAudioRoute(route) },
                                onToggleHold = { CallController.toggleHold(primary.id) },
                                onPlayDtmf = { digit -> CallController.playDtmf(digit, primary.id) },
                                onAddCall = launchAddCallDialer,
                                onEndActiveCall = { CallController.disconnectCall(primary.id) },
                                onCycleStyle = cycleStyle,
                                onToggleTheme = toggleTheme,
                                initialShowKeypad = showDialpadFromSystem,
                            )
                        }
                    }

                    CallScreenPhase.CONFERENCE -> {
                        val conference = snapshot.primaryCall ?: snapshot.allCalls.firstOrNull()
                        if (conference != null) {
                            ConferenceCallScreen(
                                conferenceCall = conference,
                                audioState = snapshot.audioState,
                                presentationStyle = preferences.callPresentationStyle,
                                onSeparateParticipant = { participantId ->
                                    CallController.separateConferenceParticipant(participantId)
                                },
                                onDisconnectParticipant = { participantId ->
                                    CallController.disconnectConferenceParticipant(participantId)
                                },
                                onToggleMute = { CallController.toggleMute() },
                                onSelectAudioRoute = { route -> CallController.setAudioRoute(route) },
                                onToggleHold = { CallController.toggleHold(conference.id) },
                                onPlayDtmf = { digit -> CallController.playDtmf(digit, conference.id) },
                                onAddCall = launchAddCallDialer,
                                onEndConference = { CallController.disconnectCall(conference.id) },
                                onCycleStyle = cycleStyle,
                                onToggleTheme = toggleTheme,
                                initialShowKeypad = showDialpadFromSystem,
                            )
                        }
                    }

                    CallScreenPhase.ACTIVE -> {
                        val active = snapshot.primaryCall ?: snapshot.allCalls.firstOrNull()
                        if (active != null) {
                            ActiveCallScreen(
                                call = active,
                                secondaryCall = snapshot.secondaryCall,
                                audioState = snapshot.audioState,
                                presentationStyle = preferences.callPresentationStyle,
                                onToggleMute = { CallController.toggleMute() },
                                onSelectAudioRoute = { route -> CallController.setAudioRoute(route) },
                                onToggleHold = { CallController.toggleHold(active.id) },
                                onSwapCalls = { CallController.swapCalls() },
                                onMergeCalls = { CallController.mergeCalls() },
                                onPlayDtmf = { digit -> CallController.playDtmf(digit, active.id) },
                                onAddCall = launchAddCallDialer,
                                onEndCall = { CallController.disconnectCall(active.id) },
                                onBack = { moveTaskToBack(true) },
                                onCycleStyle = cycleStyle,
                                onToggleTheme = toggleTheme,
                                initialShowKeypad = showDialpadFromSystem,
                            )
                        }
                    }

                    CallScreenPhase.CALL_ENDED -> {
                        val summary = snapshot.endedCallSummary ?: snapshot.primaryCall?.let { ended ->
                            EndedCallSummary(
                                callerDisplayName = ended.callerDisplayName,
                                number = ended.number,
                                photoUri = ended.photoUri,
                                durationSeconds = if (ended.connectTimeMillis > 0L) {
                                    ((System.currentTimeMillis() - ended.connectTimeMillis) / 1000L).coerceAtLeast(0L)
                                } else {
                                    0L
                                },
                                accountLabel = ended.accountLabel,
                                disconnectReason = ended.disconnectReason ?: snapshot.lastDisconnectMessage,
                                presentationRestricted = ended.presentationRestricted,
                            )
                        }
                        if (summary != null) {
                            CallEndedScreen(
                                summary = summary,
                                presentationStyle = preferences.callPresentationStyle,
                                onCallBack = {
                                    if (summary.number.isNotBlank() && !summary.presentationRestricted) {
                                        CallController.clearEndedCallSummary()
                                        app.telecomRepository.placeCall(
                                            summary.number,
                                            preferences.preferredSimAccountId,
                                        )
                                    }
                                },
                                onSendMessage = {
                                    if (summary.number.isNotBlank() && !summary.presentationRestricted) {
                                        CallController.clearEndedCallSummary()
                                        SystemIntents.launchSafely(
                                            this@CallActivity,
                                            SystemIntents.createSendMessageIntent(summary.number),
                                        )
                                        finish()
                                    }
                                },
                                onOpenContact = {
                                    if (summary.number.isNotBlank() && !summary.presentationRestricted) {
                                        CallController.clearEndedCallSummary()
                                        SystemIntents.launchSafely(
                                            this@CallActivity,
                                            SystemIntents.createAddContactIntent(summary.number),
                                        )
                                        finish()
                                    }
                                },
                                onDone = {
                                    CallController.clearEndedCallSummary()
                                    finish()
                                },
                                onCycleStyle = cycleStyle,
                                onToggleTheme = toggleTheme,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_SHOW_DIALPAD, false)) {
            requestedShowDialpad.value = true
        }
    }

    override fun onDestroy() {
        releaseProximityWakeLock()
        super.onDestroy()
    }

    private fun updateProximityWakeLock(enable: Boolean) {
        if (enable) {
            runCatching {
                val powerManager = getSystemService(PowerManager::class.java) ?: return
                if (!powerManager.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
                    return
                }
                val lock = proximityWakeLock ?: powerManager.newWakeLock(
                    PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                    PROXIMITY_WAKELOCK_TAG,
                ).also {
                    it.setReferenceCounted(false)
                    proximityWakeLock = it
                }
                if (!lock.isHeld) {
                    lock.acquire(PROXIMITY_WAKELOCK_TIMEOUT_MS)
                }
            }
        } else {
            releaseProximityWakeLock()
        }
    }

    private fun releaseProximityWakeLock() {
        runCatching {
            proximityWakeLock?.let { lock ->
                if (lock.isHeld) {
                    lock.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
                }
            }
        }
    }

    private fun enableLockScreenPresentation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
    }

    companion object {
        private const val ENDED_SUMMARY_AUTO_CLOSE_MS = 4500L
        private const val PROXIMITY_WAKELOCK_TAG = "phonix:proximity_call_screen_off"
        private const val PROXIMITY_WAKELOCK_TIMEOUT_MS = 4 * 60 * 60 * 1000L
        const val EXTRA_SHOW_DIALPAD = "com.example.phonix.extra.SHOW_DIALPAD"

        fun createIntent(context: Context, showDialpad: Boolean = false): Intent {
            return Intent(context, CallActivity::class.java).apply {
                putExtra(EXTRA_SHOW_DIALPAD, showDialpad)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
                )
            }
        }
    }
}
