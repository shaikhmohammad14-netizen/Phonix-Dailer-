package com.example.platform.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.telecom.CallController

class CallActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val waitingId = CallController.snapshot.value.waitingCall?.id
        when (intent?.action) {
            ACTION_ANSWER -> {
                if (waitingId != null) {
                    CallController.answerWaitingAndHoldCurrent()
                } else {
                    CallController.answerCall()
                }
            }
            ACTION_DECLINE -> {
                if (waitingId != null) {
                    CallController.rejectCall(waitingId)
                } else {
                    CallController.rejectCall()
                }
            }
            ACTION_END -> CallController.disconnectCall()
            ACTION_TOGGLE_MUTE -> CallController.toggleMute()
            ACTION_TOGGLE_SPEAKER -> CallController.toggleSpeaker()
        }
    }

    companion object {
        const val ACTION_ANSWER = "com.example.phonix.action.ANSWER_CALL"
        const val ACTION_DECLINE = "com.example.phonix.action.DECLINE_CALL"
        const val ACTION_END = "com.example.phonix.action.END_CALL"
        const val ACTION_TOGGLE_MUTE = "com.example.phonix.action.TOGGLE_MUTE"
        const val ACTION_TOGGLE_SPEAKER = "com.example.phonix.action.TOGGLE_SPEAKER"
    }
}
