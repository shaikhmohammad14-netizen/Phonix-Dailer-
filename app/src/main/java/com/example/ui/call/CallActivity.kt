package com.example.ui.call

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.PhonixApplication
import com.example.domain.model.UserPreferences
import com.example.telecom.CallController
import com.example.telecom.CallStateMapper
import com.example.telecom.CallStatus
import com.example.ui.activecall.ActiveCallScreen
import com.example.ui.components.PhonixAmbientBackdrop
import com.example.ui.incoming.IncomingCallScreen
import com.example.ui.outgoing.OutgoingCallScreen
import com.example.ui.theme.PhonixTheme

/**
 * Dedicated lock-screen and live call host Activity bound exclusively to real Android Telecom calls.
 */
class CallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableLockScreenPresentation()
        enableEdgeToEdge()

        val app = application as PhonixApplication

        setContent {
            val preferences by app.userPreferencesRepository.userPreferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())
            val snapshot by CallController.snapshot.collectAsStateWithLifecycle()
            val accountsState by app.phoneAccountRepository.state.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                app.phoneAccountRepository.refresh()
            }

            val primaryCall = snapshot.primaryCall
            LaunchedEffect(primaryCall?.status) {
                if (primaryCall == null || primaryCall.status == CallStatus.DISCONNECTED) {
                    finish()
                }
            }

            PhonixTheme(themeMode = preferences.themeMode) {
                PhonixAmbientBackdrop {
                    when {
                        primaryCall == null -> Unit
                        CallStateMapper.isIncomingState(primaryCall.status) -> {
                            IncomingCallScreen(
                                call = primaryCall,
                                presentationStyle = preferences.callPresentationStyle,
                                onAnswer = { CallController.answerCall(primaryCall.id) },
                                onDecline = { CallController.rejectCall(primaryCall.id) },
                                onBack = { moveTaskToBack(true) },
                            )
                        }
                        CallStateMapper.isOutgoingPreConnect(primaryCall.status) -> {
                            OutgoingCallScreen(
                                call = primaryCall,
                                audioState = snapshot.audioState,
                                availableAccounts = accountsState.accounts,
                                onSelectAccount = { accountId ->
                                    app.phoneAccountRepository.getHandleById(accountId)?.let { handle ->
                                        CallController.selectPhoneAccount(handle, callId = primaryCall.id)
                                    }
                                },
                                onToggleMute = { CallController.toggleMute() },
                                onToggleSpeaker = { CallController.toggleSpeaker() },
                                onPlayDtmf = { digit -> CallController.playDtmf(digit, primaryCall.id) },
                                onEndCall = { CallController.disconnectCall(primaryCall.id) },
                                onBack = { moveTaskToBack(true) },
                            )
                        }
                        else -> {
                            ActiveCallScreen(
                                call = primaryCall,
                                secondaryCall = snapshot.secondaryCall,
                                audioState = snapshot.audioState,
                                presentationStyle = preferences.callPresentationStyle,
                                onToggleMute = { CallController.toggleMute() },
                                onSelectAudioRoute = { route -> CallController.setAudioRoute(route) },
                                onToggleHold = { CallController.toggleHold(primaryCall.id) },
                                onSwapCalls = { CallController.swapCalls() },
                                onMergeCalls = { CallController.mergeCalls() },
                                onPlayDtmf = { digit -> CallController.playDtmf(digit, primaryCall.id) },
                                onAddCall = {
                                    startActivity(
                                        Intent(this@CallActivity, MainActivity::class.java).apply {
                                            action = Intent.ACTION_DIAL
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        },
                                    )
                                },
                                onEndCall = { CallController.disconnectCall(primaryCall.id) },
                                onBack = { moveTaskToBack(true) },
                            )
                        }
                    }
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
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    companion object {
        fun createIntent(context: Context): Intent {
            return Intent(context, CallActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
                )
            }
        }
    }
}
