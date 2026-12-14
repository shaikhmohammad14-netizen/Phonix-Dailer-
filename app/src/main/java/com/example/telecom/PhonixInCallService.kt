package com.example.telecom

import android.content.Intent
import android.os.IBinder
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.example.PhonixApplication
import com.example.platform.notifications.CallNotificationManager
import com.example.ui.call.CallActivity

/**
 * Official Android Telecom InCallService for PHONIX.
 * Never returns null from onBind(), reflects real Telecom state via CallController,
 * manages CallStyle notifications, and opens CallActivity for live calls.
 */
class PhonixInCallService : InCallService() {

    private lateinit var notificationManager: CallNotificationManager

    override fun onCreate() {
        super.onCreate()
        notificationManager = CallNotificationManager(applicationContext)
        notificationManager.ensureChannels()
        (application as? PhonixApplication)?.let { app ->
            CallController.configureResolvers(
                accountResolver = { handle -> app.phoneAccountRepository.resolveLabel(handle) },
                contactResolver = { number -> app.contactsRepository.lookupDisplayNameSync(number) },
            )
        }
        CallController.setSnapshotListener { snapshot ->
            notificationManager.updateForSnapshot(snapshot)
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        val binder = super.onBind(intent)
        CallController.onServiceBound(this)
        return binder
    }

    override fun onUnbind(intent: Intent?): Boolean {
        CallController.onServiceUnbound(this)
        notificationManager.cancelAll()
        return super.onUnbind(intent)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallController.onCallAdded(call)
        runCatching {
            startActivity(CallActivity.createIntent(applicationContext))
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallController.onCallRemoved(call)
    }

    @Deprecated("Overrides Android Telecom InCallService callback for broad API compatibility")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        @Suppress("DEPRECATION")
        super.onCallAudioStateChanged(audioState)
        CallController.onCallAudioStateChanged(audioState)
    }

    override fun onDestroy() {
        CallController.setSnapshotListener(null)
        notificationManager.cancelAll()
        super.onDestroy()
    }
}
