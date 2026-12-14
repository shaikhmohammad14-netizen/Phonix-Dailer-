package com.example.telecom

import android.os.Build
import android.telecom.Call
import android.telecom.DisconnectCause

enum class CallStatus {
    NEW,
    DIALING,
    RINGING,
    HOLDING,
    ACTIVE,
    DISCONNECTING,
    DISCONNECTED,
    CONNECTING,
    SELECT_PHONE_ACCOUNT,
    UNKNOWN,
}

data class ActiveCallModel(
    val id: String,
    val number: String,
    val callerDisplayName: String?,
    val status: CallStatus,
    val connectTimeMillis: Long,
    val isIncoming: Boolean,
    val isConference: Boolean,
    val canHold: Boolean,
    val canSwap: Boolean,
    val canMerge: Boolean,
    val canMute: Boolean,
    val accountLabel: String?,
    val disconnectReason: String?,
    val presentationRestricted: Boolean,
)

object CallStateMapper {

    fun mapTelecomState(state: Int): CallStatus = when (state) {
        Call.STATE_NEW -> CallStatus.NEW
        Call.STATE_DIALING -> CallStatus.DIALING
        Call.STATE_RINGING -> CallStatus.RINGING
        Call.STATE_HOLDING -> CallStatus.HOLDING
        Call.STATE_ACTIVE -> CallStatus.ACTIVE
        Call.STATE_DISCONNECTING -> CallStatus.DISCONNECTING
        Call.STATE_DISCONNECTED -> CallStatus.DISCONNECTED
        Call.STATE_CONNECTING -> CallStatus.CONNECTING
        Call.STATE_SELECT_PHONE_ACCOUNT -> CallStatus.SELECT_PHONE_ACCOUNT
        else -> CallStatus.UNKNOWN
    }

    fun isIncomingState(status: CallStatus): Boolean = status == CallStatus.RINGING

    fun isOutgoingPreConnect(status: CallStatus): Boolean =
        status == CallStatus.DIALING ||
            status == CallStatus.CONNECTING ||
            status == CallStatus.SELECT_PHONE_ACCOUNT ||
            status == CallStatus.NEW

    fun isOngoingLiveCall(status: CallStatus): Boolean =
        status == CallStatus.ACTIVE || status == CallStatus.HOLDING

    fun fromTelecomCall(
        call: Call,
        callId: String,
        resolvedContactName: String? = null,
        accountLabel: String? = null,
    ): ActiveCallModel {
        val details = call.details
        val rawState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            details.state
        } else {
            @Suppress("DEPRECATION")
            call.state
        }
        val status = mapTelecomState(rawState)
        val handleNumber = details?.handle?.schemeSpecificPart.orEmpty()
        val telecomDisplayName = details?.callerDisplayName?.takeIf { it.isNotBlank() }
        val capabilities = details?.callCapabilities ?: 0
        val properties = details?.callProperties ?: 0

        val isIncoming = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            details?.callDirection == Call.Details.DIRECTION_INCOMING
        } else {
            status == CallStatus.RINGING
        }

        val presentation = details?.handlePresentation ?: android.telecom.TelecomManager.PRESENTATION_ALLOWED
        val restricted = presentation != android.telecom.TelecomManager.PRESENTATION_ALLOWED

        val disconnectCause: DisconnectCause? = details?.disconnectCause
        val disconnectLabel = disconnectCause?.label?.toString()?.takeIf { it.isNotBlank() }
            ?: disconnectCause?.reason?.takeIf { it.isNotBlank() }

        return ActiveCallModel(
            id = callId,
            number = if (restricted) "" else handleNumber,
            callerDisplayName = resolvedContactName ?: telecomDisplayName,
            status = status,
            connectTimeMillis = details?.connectTimeMillis ?: 0L,
            isIncoming = isIncoming,
            isConference = (properties and Call.Details.PROPERTY_CONFERENCE) != 0,
            canHold = (capabilities and Call.Details.CAPABILITY_HOLD) != 0 ||
                (capabilities and Call.Details.CAPABILITY_SUPPORT_HOLD) != 0,
            canSwap = (capabilities and Call.Details.CAPABILITY_SWAP_CONFERENCE) != 0,
            canMerge = (capabilities and Call.Details.CAPABILITY_MERGE_CONFERENCE) != 0,
            canMute = (capabilities and Call.Details.CAPABILITY_MUTE) != 0,
            accountLabel = accountLabel,
            disconnectReason = disconnectLabel,
            presentationRestricted = restricted,
        )
    }
}
