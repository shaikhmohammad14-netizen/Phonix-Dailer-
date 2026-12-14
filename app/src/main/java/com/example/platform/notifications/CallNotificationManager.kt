package com.example.platform.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import com.example.R
import com.example.telecom.ActiveCallModel
import com.example.telecom.CallStatus
import com.example.telecom.TelecomCallSnapshot
import com.example.ui.call.CallActivity

class CallNotificationManager(private val context: Context) {

    private val notificationManager: NotificationManager? =
        context.getSystemService(NotificationManager::class.java)

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = notificationManager ?: return

        val incomingChannel = NotificationChannel(
            CHANNEL_INCOMING,
            context.getString(R.string.notification_channel_incoming_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_incoming_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING,
            context.getString(R.string.notification_channel_ongoing_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_ongoing_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(incomingChannel)
        manager.createNotificationChannel(ongoingChannel)
    }

    fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canUseFullScreenIntent(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            notificationManager?.canUseFullScreenIntent() == true
        } else {
            true
        }
    }

    fun createFullScreenIntentSettingsIntent(): Intent {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            else -> {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        }
    }

    fun buildNotificationForSnapshot(
        snapshot: TelecomCallSnapshot,
        forForegroundService: Boolean,
    ): Notification? {
        val primary = snapshot.waitingCall ?: snapshot.primaryCall
        if (primary == null || primary.status == CallStatus.DISCONNECTED) {
            return null
        }
        ensureChannels()

        val fullScreenIntent = PendingIntent.getActivity(
            context,
            REQ_OPEN_CALL_UI,
            CallActivity.createIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val callerLabel = resolveDisplayCaller(primary)
        val isIncoming = primary.status == CallStatus.RINGING
        val allowFullScreen = canUseFullScreenIntent()

        return when {
            shouldUseIncomingCallStyle(isIncoming, allowFullScreen) -> {
                buildIncomingCallStyleNotification(
                    callerLabel = callerLabel,
                    fullScreenIntent = fullScreenIntent,
                )
            }
            isIncoming -> {
                buildStandardIncomingNotification(
                    callerLabel = callerLabel,
                    contentIntent = fullScreenIntent,
                )
            }
            shouldUseOngoingCallStyle(isIncoming, forForegroundService) -> {
                buildOngoingCallStyleNotification(
                    call = primary,
                    callerLabel = callerLabel,
                    isMuted = snapshot.audioState.isMuted,
                    isSpeaker = snapshot.audioState.activeRoute == com.example.telecom.AudioRoute.SPEAKER,
                    contentIntent = fullScreenIntent,
                )
            }
            else -> {
                buildOngoingCallNotification(
                    call = primary,
                    callerLabel = callerLabel,
                    isMuted = snapshot.audioState.isMuted,
                    isSpeaker = snapshot.audioState.activeRoute == com.example.telecom.AudioRoute.SPEAKER,
                    contentIntent = fullScreenIntent,
                )
            }
        }
    }

    fun updateForSnapshot(snapshot: TelecomCallSnapshot) {
        val manager = notificationManager ?: return
        val primary = snapshot.waitingCall ?: snapshot.primaryCall
        if (primary == null || primary.status == CallStatus.DISCONNECTED) {
            manager.cancel(NOTIFICATION_ID_CALL)
            return
        }
        if (!canPostNotifications()) return

        val notification = buildNotificationForSnapshot(
            snapshot = snapshot,
            forForegroundService = false,
        ) ?: return

        try {
            manager.notify(NOTIFICATION_ID_CALL, notification)
        } catch (_: IllegalArgumentException) {
            // Android 14+ strictly enforces CallStyle requirements (foreground service or fullScreenIntent).
            // Fall back to a standard CATEGORY_CALL notification so live calls never crash.
            val fullScreenIntent = PendingIntent.getActivity(
                context,
                REQ_OPEN_CALL_UI,
                CallActivity.createIntent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val callerLabel = resolveDisplayCaller(primary)
            val isIncoming = primary.status == CallStatus.RINGING
            val fallback = if (isIncoming) {
                buildStandardIncomingNotification(callerLabel, fullScreenIntent)
            } else {
                buildOngoingCallNotification(
                    call = primary,
                    callerLabel = callerLabel,
                    isMuted = snapshot.audioState.isMuted,
                    isSpeaker = snapshot.audioState.activeRoute == com.example.telecom.AudioRoute.SPEAKER,
                    contentIntent = fullScreenIntent,
                )
            }
            runCatching { manager.notify(NOTIFICATION_ID_CALL, fallback) }
        } catch (_: SecurityException) {
            // Ignore if notification permission was revoked mid-call.
        }
    }

    fun cancelAll() {
        notificationManager?.cancel(NOTIFICATION_ID_CALL)
    }

    private fun buildIncomingCallStyleNotification(
        callerLabel: String,
        fullScreenIntent: PendingIntent,
    ): Notification {
        val person = Person.Builder()
            .setName(callerLabel)
            .setImportant(true)
            .build()
        val answerIntent = actionPendingIntent(CallActionReceiver.ACTION_ANSWER, REQ_ANSWER)
        val declineIntent = actionPendingIntent(CallActionReceiver.ACTION_DECLINE, REQ_DECLINE)
        return NotificationCompat.Builder(context, CHANNEL_INCOMING)
            .setSmallIcon(R.drawable.ic_phonix_logo)
            .setContentIntent(fullScreenIntent)
            .setFullScreenIntent(fullScreenIntent, true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
            .setStyle(
                NotificationCompat.CallStyle.forIncomingCall(
                    person,
                    declineIntent,
                    answerIntent,
                ),
            )
            .build()
    }

    private fun buildOngoingCallStyleNotification(
        call: ActiveCallModel,
        callerLabel: String,
        isMuted: Boolean,
        isSpeaker: Boolean,
        contentIntent: PendingIntent,
    ): Notification {
        val person = Person.Builder()
            .setName(callerLabel)
            .setImportant(true)
            .build()
        val hangupIntent = actionPendingIntent(CallActionReceiver.ACTION_END, REQ_END)
        val muteIntent = actionPendingIntent(CallActionReceiver.ACTION_TOGGLE_MUTE, REQ_MUTE)
        val speakerIntent = actionPendingIntent(CallActionReceiver.ACTION_TOGGLE_SPEAKER, REQ_SPEAKER)
        val muteLabel = context.getString(
            if (isMuted) R.string.active_call_control_unmute else R.string.active_call_control_mute,
        )
        val speakerLabel = context.getString(R.string.active_call_control_speaker)

        val builder = NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_phonix_logo)
            .setContentIntent(contentIntent)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOngoing(true)
            .setAutoCancel(false)
            .setStyle(
                NotificationCompat.CallStyle.forOngoingCall(
                    person,
                    hangupIntent,
                ),
            )
            .addAction(0, muteLabel, muteIntent)
            .addAction(0, speakerLabel, speakerIntent)

        if (call.connectTimeMillis > 0L && call.status == CallStatus.ACTIVE) {
            builder.setWhen(call.connectTimeMillis).setUsesChronometer(true)
        }
        return builder.build()
    }

    private fun buildStandardIncomingNotification(
        callerLabel: String,
        contentIntent: PendingIntent,
    ): Notification {
        val answerIntent = actionPendingIntent(CallActionReceiver.ACTION_ANSWER, REQ_ANSWER)
        val declineIntent = actionPendingIntent(CallActionReceiver.ACTION_DECLINE, REQ_DECLINE)
        return NotificationCompat.Builder(context, CHANNEL_INCOMING)
            .setSmallIcon(R.drawable.ic_phonix_logo)
            .setContentTitle(callerLabel)
            .setContentText(context.getString(R.string.call_status_ringing))
            .setContentIntent(contentIntent)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setAutoCancel(false)
            .addAction(0, context.getString(R.string.incoming_call_action_decline), declineIntent)
            .addAction(0, context.getString(R.string.incoming_call_action_answer), answerIntent)
            .build()
    }

    private fun buildOngoingCallNotification(
        call: ActiveCallModel,
        callerLabel: String,
        isMuted: Boolean,
        isSpeaker: Boolean,
        contentIntent: PendingIntent,
    ): Notification {
        val hangupIntent = actionPendingIntent(CallActionReceiver.ACTION_END, REQ_END)
        val muteIntent = actionPendingIntent(CallActionReceiver.ACTION_TOGGLE_MUTE, REQ_MUTE)
        val speakerIntent = actionPendingIntent(CallActionReceiver.ACTION_TOGGLE_SPEAKER, REQ_SPEAKER)
        val statusText = when (call.status) {
            CallStatus.DIALING, CallStatus.NEW -> context.getString(R.string.call_status_dialing)
            CallStatus.CONNECTING -> context.getString(R.string.call_status_connecting)
            CallStatus.HOLDING -> context.getString(R.string.call_status_holding)
            CallStatus.SELECT_PHONE_ACCOUNT -> context.getString(R.string.call_status_select_account)
            else -> context.getString(R.string.call_status_active)
        }
        val muteLabel = context.getString(
            if (isMuted) R.string.active_call_control_unmute else R.string.active_call_control_mute,
        )
        val speakerLabel = if (isSpeaker) {
            context.getString(R.string.audio_route_speaker)
        } else {
            context.getString(R.string.active_call_control_speaker)
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_phonix_logo)
            .setContentTitle(callerLabel)
            .setContentText(statusText)
            .setContentIntent(contentIntent)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOngoing(true)
            .setAutoCancel(false)
            .addAction(0, muteLabel, muteIntent)
            .addAction(0, speakerLabel, speakerIntent)
            .addAction(0, context.getString(R.string.active_call_end), hangupIntent)

        if (call.connectTimeMillis > 0L && call.status == CallStatus.ACTIVE) {
            builder.setWhen(call.connectTimeMillis).setUsesChronometer(true)
        }
        return builder.build()
    }

    private fun actionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, CallActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun resolveDisplayCaller(call: ActiveCallModel): String {
        if (call.presentationRestricted) {
            return context.getString(R.string.call_unknown_caller)
        }
        return call.callerDisplayName?.takeIf { it.isNotBlank() }
            ?: call.number.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.call_unknown_caller)
    }

    companion object {
        const val CHANNEL_INCOMING = "phonix_incoming_calls"
        const val CHANNEL_ONGOING = "phonix_ongoing_calls"
        const val NOTIFICATION_ID_CALL = 4001
        private const val REQ_OPEN_CALL_UI = 100
        private const val REQ_ANSWER = 101
        private const val REQ_DECLINE = 102
        private const val REQ_END = 103
        private const val REQ_MUTE = 104
        private const val REQ_SPEAKER = 105

        /**
         * On Android 14+ (API 34+), Notification.CallStyle requires either a foreground service,
         * a user-initiated job, or a fullScreenIntent. Only use CallStyle.forIncomingCall when
         * posting an incoming call notification with fullScreenIntent enabled.
         */
        internal fun shouldUseIncomingCallStyle(
            isIncoming: Boolean,
            canUseFullScreenIntent: Boolean,
        ): Boolean = isIncoming && canUseFullScreenIntent

        /**
         * Only use CallStyle.forOngoingCall (which displays the native green status bar call chip)
         * when PhonixInCallService is actively promoted via ServiceCompat.startForeground().
         */
        internal fun shouldUseOngoingCallStyle(
            isIncoming: Boolean,
            forForegroundService: Boolean,
        ): Boolean = !isIncoming && forForegroundService
    }
}
