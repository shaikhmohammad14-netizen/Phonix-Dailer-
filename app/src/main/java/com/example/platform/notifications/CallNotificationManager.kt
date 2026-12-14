package com.example.platform.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING,
            context.getString(R.string.notification_channel_ongoing_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_ongoing_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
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
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = android.net.Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun updateForSnapshot(snapshot: TelecomCallSnapshot) {
        val manager = notificationManager ?: return
        val primary = snapshot.primaryCall
        if (primary == null || primary.status == CallStatus.DISCONNECTED) {
            manager.cancel(NOTIFICATION_ID_CALL)
            return
        }
        if (!canPostNotifications()) return
        ensureChannels()

        val fullScreenIntent = PendingIntent.getActivity(
            context,
            REQ_OPEN_CALL_UI,
            CallActivity.createIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val callerLabel = resolveDisplayCaller(primary)
        val person = Person.Builder()
            .setName(callerLabel)
            .setImportant(true)
            .build()

        val isIncoming = primary.status == CallStatus.RINGING
        val channelId = if (isIncoming) CHANNEL_INCOMING else CHANNEL_ONGOING

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_phonix_logo)
            .setContentIntent(fullScreenIntent)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)

        if (isIncoming) {
            val answerIntent = actionPendingIntent(CallActionReceiver.ACTION_ANSWER, REQ_ANSWER)
            val declineIntent = actionPendingIntent(CallActionReceiver.ACTION_DECLINE, REQ_DECLINE)
            builder
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setStyle(
                    NotificationCompat.CallStyle.forIncomingCall(
                        person,
                        declineIntent,
                        answerIntent,
                    ),
                )
            if (canUseFullScreenIntent()) {
                builder.setFullScreenIntent(fullScreenIntent, true)
            }
        } else {
            val hangupIntent = actionPendingIntent(CallActionReceiver.ACTION_END, REQ_END)
            builder
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setStyle(
                    NotificationCompat.CallStyle.forOngoingCall(
                        person,
                        hangupIntent,
                    ),
                )
            if (primary.connectTimeMillis > 0L && primary.status == CallStatus.ACTIVE) {
                builder.setWhen(primary.connectTimeMillis).setUsesChronometer(true)
            }
        }

        manager.notify(NOTIFICATION_ID_CALL, builder.build())
    }

    fun cancelAll() {
        notificationManager?.cancel(NOTIFICATION_ID_CALL)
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
    }
}
