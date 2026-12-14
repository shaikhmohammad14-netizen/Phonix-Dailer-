package com.example.telecom

import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.InCallService
import androidx.core.app.ServiceCompat
import com.example.PhonixApplication
import com.example.platform.notifications.CallNotificationManager
import com.example.ui.call.CallActivity

/**
 * Official Android Telecom InCallService for PHONIX.
 * - Never returns null from onBind().
 * - Runs as a FOREGROUND_SERVICE_TYPE_PHONE_CALL while real calls are live so Android 12–16
 *   displays the native green status-bar CallStyle chip and protects the active call UI.
 * - Overrides onBringToForeground(showDialpad) so tapping the status-bar call chip or headset
 *   immediately reopens PHONIX's real CallActivity.
 * - Observes both Android 14+ CallEndpoint/Mute callbacks and API 24–33 CallAudioState callbacks.
 */
class PhonixInCallService : InCallService() {

    private lateinit var notificationManager: CallNotificationManager
    private var isInForeground: Boolean = false

    override fun onCreate() {
        super.onCreate()
        notificationManager = CallNotificationManager(applicationContext)
        notificationManager.ensureChannels()
        (application as? PhonixApplication)?.let { app ->
            CallController.configureResolvers(
                accountResolver = { handle -> app.phoneAccountRepository.resolveLabel(handle) },
                contactInfoResolver = { number -> app.contactsRepository.lookupCallerInfoSync(number) },
            )
        }
        CallController.setSnapshotListener { snapshot ->
            syncForegroundAndNotification(snapshot)
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        val binder = super.onBind(intent)
        CallController.onServiceBound(this)
        if (!calls.isNullOrEmpty()) {
            launchCallActivitySafely(showDialpad = false)
        }
        return binder
    }

    override fun onUnbind(intent: Intent?): Boolean {
        CallController.onServiceUnbound(this)
        stopForegroundSafely()
        notificationManager.cancelAll()
        return super.onUnbind(intent)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallController.onCallAdded(call)
        launchCallActivitySafely(showDialpad = false)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallController.onCallRemoved(call)
    }

    override fun onBringToForeground(showDialpad: Boolean) {
        super.onBringToForeground(showDialpad)
        launchCallActivitySafely(showDialpad = showDialpad)
    }

    override fun onCallEndpointChanged(callEndpoint: CallEndpoint) {
        super.onCallEndpointChanged(callEndpoint)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            CallController.onCallEndpointChanged(callEndpoint)
        }
    }

    override fun onAvailableCallEndpointsChanged(availableEndpoints: List<CallEndpoint>) {
        super.onAvailableCallEndpointsChanged(availableEndpoints)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            CallController.onAvailableCallEndpointsChanged(availableEndpoints)
        }
    }

    override fun onMuteStateChanged(isMuted: Boolean) {
        super.onMuteStateChanged(isMuted)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            CallController.onMuteStateChanged(isMuted)
        }
    }

    @Deprecated("Overrides Android Telecom InCallService callback for API 24-33 compatibility")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        @Suppress("DEPRECATION")
        super.onCallAudioStateChanged(audioState)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            CallController.onCallAudioStateChanged(audioState)
        }
    }

    override fun onDestroy() {
        CallController.setSnapshotListener(null)
        stopForegroundSafely()
        notificationManager.cancelAll()
        super.onDestroy()
    }

    private fun syncForegroundAndNotification(snapshot: TelecomCallSnapshot) {
        val primary = snapshot.waitingCall ?: snapshot.primaryCall
        val hasLiveCall = primary != null && primary.status != CallStatus.DISCONNECTED

        if (!hasLiveCall) {
            stopForegroundSafely()
            notificationManager.cancelAll()
            return
        }

        val fgNotification = notificationManager.buildNotificationForSnapshot(
            snapshot = snapshot,
            forForegroundService = true,
        )
        if (fgNotification == null) {
            stopForegroundSafely()
            notificationManager.cancelAll()
            return
        }

        val promoted = runCatching {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                CallNotificationManager.NOTIFICATION_ID_CALL,
                fgNotification,
                fgsType,
            )
            isInForeground = true
            true
        }.getOrDefault(false)

        if (!promoted) {
            notificationManager.updateForSnapshot(snapshot)
        }
    }

    private fun stopForegroundSafely() {
        if (isInForeground) {
            runCatching {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            }
            isInForeground = false
        }
    }

    private fun launchCallActivitySafely(showDialpad: Boolean) {
        runCatching {
            startActivity(CallActivity.createIntent(applicationContext, showDialpad = showDialpad))
        }
    }
}
