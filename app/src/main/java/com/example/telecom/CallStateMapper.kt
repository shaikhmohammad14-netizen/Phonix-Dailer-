package com.example.telecom

import android.os.Build
import android.telecom.Call
import android.telecom.DisconnectCause
import androidx.annotation.DrawableRes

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

/**
 * Canonical 7-screen call presentation phase resolved from real Telecom state
 * (or simulated state inside PHONIX UI Studio preview mode).
 */
enum class CallScreenPhase {
    INCOMING,
    OUTGOING,
    ACTIVE,
    CALL_WAITING,
    MULTIPLE_CALLS,
    CONFERENCE,
    CALL_ENDED,
    NONE,
}

data class ConferenceParticipant(
    val id: String,
    val number: String,
    val displayName: String?,
    val photoUri: String? = null,
    val canSeparate: Boolean = false,
    val canDisconnect: Boolean = true,
    @DrawableRes val previewPortraitRes: Int? = null,
)

data class EndedCallSummary(
    val callerDisplayName: String?,
    val number: String,
    val photoUri: String? = null,
    val durationSeconds: Long,
    val accountLabel: String?,
    val disconnectReason: String?,
    val presentationRestricted: Boolean = false,
    @DrawableRes val previewPortraitRes: Int? = null,
)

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
    val photoUri: String? = null,
    val conferenceParticipants: List<ConferenceParticipant> = emptyList(),
    @DrawableRes val previewPortraitRes: Int? = null,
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
        Call.STATE_CONNECTING, Call.STATE_PULLING_CALL -> CallStatus.CONNECTING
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

    /**
     * Resolves which of the 7 PHONIX call screens should be shown for a given Telecom snapshot.
     */
    fun resolveCallScreenPhase(snapshot: TelecomCallSnapshot): CallScreenPhase {
        val liveCalls = snapshot.allCalls.filter { it.status != CallStatus.DISCONNECTED }
        if (liveCalls.isEmpty()) {
            return if (snapshot.endedCallSummary != null ||
                snapshot.primaryCall?.status == CallStatus.DISCONNECTED
            ) {
                CallScreenPhase.CALL_ENDED
            } else {
                CallScreenPhase.NONE
            }
        }

        val ringingCall = liveCalls.firstOrNull { isIncomingState(it.status) }
        val ongoingCalls = liveCalls.filter { isOngoingLiveCall(it.status) }

        if (ringingCall != null && ongoingCalls.isNotEmpty()) {
            return CallScreenPhase.CALL_WAITING
        }

        val primary = snapshot.primaryCall?.takeIf { it.status != CallStatus.DISCONNECTED }
            ?: liveCalls.first()

        return when {
            isIncomingState(primary.status) -> CallScreenPhase.INCOMING
            isOutgoingPreConnect(primary.status) -> CallScreenPhase.OUTGOING
            primary.isConference || primary.conferenceParticipants.isNotEmpty() -> CallScreenPhase.CONFERENCE
            liveCalls.size >= 2 -> CallScreenPhase.MULTIPLE_CALLS
            else -> CallScreenPhase.ACTIVE
        }
    }

    fun fromTelecomCall(
        call: Call,
        callId: String,
        resolvedContactName: String? = null,
        resolvedPhotoUri: String? = null,
        accountLabel: String? = null,
        conferenceParticipants: List<ConferenceParticipant> = emptyList(),
        fallbackConnectTimeMillis: Long = 0L,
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

        val detailsConnectTime = details?.connectTimeMillis ?: 0L
        val effectiveConnectTime = if (detailsConnectTime > 0L) {
            detailsConnectTime
        } else {
            fallbackConnectTimeMillis
        }

        return ActiveCallModel(
            id = callId,
            number = if (restricted) "" else handleNumber,
            callerDisplayName = resolvedContactName ?: telecomDisplayName,
            status = status,
            connectTimeMillis = effectiveConnectTime,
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
            photoUri = if (restricted) null else resolvedPhotoUri,
            conferenceParticipants = conferenceParticipants,
            previewPortraitRes = null,
        )
    }
}
