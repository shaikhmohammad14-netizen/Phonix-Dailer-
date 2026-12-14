package com.example.ui.callpreview

import com.example.R
import com.example.domain.model.PhoneAccountSummary
import com.example.telecom.ActiveCallModel
import com.example.telecom.AudioRoute
import com.example.telecom.CallAudioSnapshot
import com.example.telecom.CallStatus
import com.example.telecom.ConferenceParticipant
import com.example.telecom.EndedCallSummary

/**
 * All 7 original PHONIX Stitch call UI screens available in Settings -> PHONIX UI Studio -> Call Screen Preview.
 */
enum class CallPreviewScreenType {
    INCOMING,
    OUTGOING,
    ACTIVE,
    CALL_WAITING,
    MULTIPLE_CALLS,
    CONFERENCE,
    CALL_ENDED,
}

/**
 * Isolated DEMO-only state container for PHONIX Call Screen Preview Studio.
 * Sample contacts and simulated states MUST NEVER be used in real Telecom or Contacts flows.
 */
data class CallPreviewSessionState(
    val currentScreen: CallPreviewScreenType = CallPreviewScreenType.INCOMING,
    val isMuted: Boolean = false,
    val activeRoute: AudioRoute = AudioRoute.EARPIECE,
    val isHeld: Boolean = false,
    val swappedLines: Boolean = false,
    val outgoingSimLabel: String = "SIM 1 · HD",
    val activeCallerKey: String = CALLER_ELENA,
    val conferenceParticipants: List<ConferenceParticipant> = CallPreviewDemoData.defaultConferenceParticipants,
    val endedSummary: EndedCallSummary = CallPreviewDemoData.defaultEndedSummary,
) {
    fun audioSnapshot(): CallAudioSnapshot = CallAudioSnapshot(
        isMuted = isMuted,
        activeRoute = activeRoute,
        supportedRoutes = setOf(
            AudioRoute.EARPIECE,
            AudioRoute.SPEAKER,
            AudioRoute.BLUETOOTH,
        ),
        bluetoothDeviceNames = listOf("Pixel Buds Pro (Demo)"),
    )

    fun nextScreen(): CallPreviewSessionState {
        val entries = CallPreviewScreenType.entries
        val next = entries[(entries.indexOf(currentScreen) + 1) % entries.size]
        return selectScreen(next)
    }

    fun previousScreen(): CallPreviewSessionState {
        val entries = CallPreviewScreenType.entries
        val prev = entries[(entries.indexOf(currentScreen) - 1 + entries.size) % entries.size]
        return selectScreen(prev)
    }

    fun selectScreen(screen: CallPreviewScreenType): CallPreviewSessionState {
        val resetParticipants = if (screen == CallPreviewScreenType.CONFERENCE && conferenceParticipants.size < 2) {
            CallPreviewDemoData.defaultConferenceParticipants
        } else {
            conferenceParticipants
        }
        return copy(
            currentScreen = screen,
            isHeld = false,
            conferenceParticipants = resetParticipants,
        )
    }

    fun toggleMute(): CallPreviewSessionState = copy(isMuted = !isMuted)

    fun selectAudioRoute(route: AudioRoute): CallPreviewSessionState = copy(activeRoute = route)

    fun toggleSpeaker(): CallPreviewSessionState = copy(
        activeRoute = if (activeRoute == AudioRoute.SPEAKER) AudioRoute.EARPIECE else AudioRoute.SPEAKER,
    )

    fun toggleHold(): CallPreviewSessionState = copy(isHeld = !isHeld)

    fun swapLines(): CallPreviewSessionState = copy(swappedLines = !swappedLines)

    fun answerIncoming(): CallPreviewSessionState = copy(
        currentScreen = CallPreviewScreenType.ACTIVE,
        activeCallerKey = CALLER_ELENA,
        isHeld = false,
    )

    fun connectOutgoingNow(): CallPreviewSessionState = copy(
        currentScreen = CallPreviewScreenType.ACTIVE,
        activeCallerKey = CALLER_ELENA,
        isHeld = false,
    )

    fun holdAndAnswerWaiting(): CallPreviewSessionState = copy(
        currentScreen = CallPreviewScreenType.MULTIPLE_CALLS,
        swappedLines = true,
        isHeld = false,
    )

    fun endCurrentAndAnswerWaiting(): CallPreviewSessionState = copy(
        currentScreen = CallPreviewScreenType.ACTIVE,
        activeCallerKey = CALLER_MARCUS,
        isHeld = false,
    )

    fun mergeToConference(): CallPreviewSessionState = copy(
        currentScreen = CallPreviewScreenType.CONFERENCE,
        isHeld = false,
        conferenceParticipants = CallPreviewDemoData.defaultConferenceParticipants,
    )

    fun separateParticipant(participantId: String): CallPreviewSessionState {
        val remaining = conferenceParticipants.filterNot { it.id == participantId }
        return copy(
            currentScreen = CallPreviewScreenType.MULTIPLE_CALLS,
            conferenceParticipants = remaining.ifEmpty { CallPreviewDemoData.defaultConferenceParticipants },
        )
    }

    fun removeParticipant(participantId: String): CallPreviewSessionState {
        val remaining = conferenceParticipants.filterNot { it.id == participantId }
        return if (remaining.size <= 1) {
            copy(
                currentScreen = CallPreviewScreenType.ACTIVE,
                conferenceParticipants = CallPreviewDemoData.defaultConferenceParticipants,
            )
        } else {
            copy(conferenceParticipants = remaining)
        }
    }

    fun endCall(reason: String, durationSeconds: Long = 264L): CallPreviewSessionState {
        val summaryBase = when (activeCallerKey) {
            CALLER_MARCUS -> CallPreviewDemoData.marcusEndedSummary
            else -> CallPreviewDemoData.defaultEndedSummary
        }
        return copy(
            currentScreen = CallPreviewScreenType.CALL_ENDED,
            isHeld = false,
            endedSummary = summaryBase.copy(
                durationSeconds = durationSeconds,
                disconnectReason = reason,
            ),
        )
    }

    fun callBackFromEnded(): CallPreviewSessionState = copy(
        currentScreen = CallPreviewScreenType.OUTGOING,
        isMuted = false,
        isHeld = false,
    )

    companion object {
        const val CALLER_ELENA = "elena"
        const val CALLER_MARCUS = "marcus"
    }
}

/**
 * Sample demo contacts & models strictly isolated to PHONIX UI Studio Preview mode.
 */
object CallPreviewDemoData {

    val demoAccounts: List<PhoneAccountSummary> = listOf(
        PhoneAccountSummary(
            id = "demo_sim_1",
            label = "SIM 1 · HD",
            slotIndex = 0,
            accentColorArgb = 0xFFF97316.toInt(),
        ),
        PhoneAccountSummary(
            id = "demo_sim_2",
            label = "SIM 2 · 5G",
            slotIndex = 1,
            accentColorArgb = 0xFFFB923C.toInt(),
        ),
    )

    val defaultConferenceParticipants: List<ConferenceParticipant> = listOf(
        ConferenceParticipant(
            id = "demo_conf_elena",
            number = "+1 (415) 555-0192",
            displayName = "Elena Vance",
            canSeparate = true,
            canDisconnect = true,
            previewPortraitRes = R.drawable.img_preview_elena_1797244808017,
        ),
        ConferenceParticipant(
            id = "demo_conf_marcus",
            number = "+1 (415) 555-0148",
            displayName = "Marcus Chen",
            canSeparate = true,
            canDisconnect = true,
            previewPortraitRes = R.drawable.img_preview_marcus_1797244807635,
        ),
        ConferenceParticipant(
            id = "demo_conf_aria",
            number = "+1 (415) 555-0174",
            displayName = "Aria Patel",
            canSeparate = true,
            canDisconnect = true,
            previewPortraitRes = R.drawable.img_preview_aria_1797244807710,
        ),
    )

    val defaultEndedSummary = EndedCallSummary(
        callerDisplayName = "Elena Vance",
        number = "+1 (415) 555-0192",
        durationSeconds = 264L,
        accountLabel = "SIM 1 · HD",
        disconnectReason = "Call ended normally",
        previewPortraitRes = R.drawable.img_preview_elena_1797244808017,
    )

    val marcusEndedSummary = EndedCallSummary(
        callerDisplayName = "Marcus Chen",
        number = "+1 (415) 555-0148",
        durationSeconds = 118L,
        accountLabel = "SIM 1 · HD",
        disconnectReason = "Call ended normally",
        previewPortraitRes = R.drawable.img_preview_marcus_1797244807635,
    )

    fun incomingCall(): ActiveCallModel = ActiveCallModel(
        id = "demo_incoming_1",
        number = "+1 (415) 555-0192",
        callerDisplayName = "Elena Vance",
        status = CallStatus.RINGING,
        connectTimeMillis = 0L,
        isIncoming = true,
        isConference = false,
        canHold = true,
        canSwap = false,
        canMerge = false,
        canMute = true,
        accountLabel = "SIM 1",
        disconnectReason = null,
        presentationRestricted = false,
        previewPortraitRes = R.drawable.img_preview_elena_1797244808017,
    )

    fun outgoingCall(simLabel: String): ActiveCallModel = ActiveCallModel(
        id = "demo_outgoing_1",
        number = "+1 (415) 555-0192",
        callerDisplayName = "Elena Vance",
        status = CallStatus.DIALING,
        connectTimeMillis = 0L,
        isIncoming = false,
        isConference = false,
        canHold = false,
        canSwap = false,
        canMerge = false,
        canMute = true,
        accountLabel = simLabel,
        disconnectReason = null,
        presentationRestricted = false,
        previewPortraitRes = R.drawable.img_preview_elena_1797244808017,
    )

    fun activeCall(state: CallPreviewSessionState): ActiveCallModel {
        val isMarcus = state.activeCallerKey == CallPreviewSessionState.CALLER_MARCUS
        return ActiveCallModel(
            id = if (isMarcus) "demo_active_marcus" else "demo_active_elena",
            number = if (isMarcus) "+1 (415) 555-0148" else "+1 (415) 555-0192",
            callerDisplayName = if (isMarcus) "Marcus Chen" else "Elena Vance",
            status = if (state.isHeld) CallStatus.HOLDING else CallStatus.ACTIVE,
            connectTimeMillis = 0L,
            isIncoming = false,
            isConference = false,
            canHold = true,
            canSwap = false,
            canMerge = false,
            canMute = true,
            accountLabel = "HD VOICE · 5G",
            disconnectReason = null,
            presentationRestricted = false,
            previewPortraitRes = if (isMarcus) {
                R.drawable.img_preview_marcus_1797244807635
            } else {
                R.drawable.img_preview_elena_1797244808017
            },
        )
    }

    fun waitingIncomingCall(): ActiveCallModel = ActiveCallModel(
        id = "demo_waiting_marcus",
        number = "+1 (415) 555-0148",
        callerDisplayName = "Marcus Chen",
        status = CallStatus.RINGING,
        connectTimeMillis = 0L,
        isIncoming = true,
        isConference = false,
        canHold = true,
        canSwap = true,
        canMerge = true,
        canMute = true,
        accountLabel = "SIM 2",
        disconnectReason = null,
        presentationRestricted = false,
        previewPortraitRes = R.drawable.img_preview_marcus_1797244807635,
    )

    fun multipleCallPair(state: CallPreviewSessionState): Pair<ActiveCallModel, ActiveCallModel> {
        val elena = ActiveCallModel(
            id = "demo_multi_elena",
            number = "+1 (415) 555-0192",
            callerDisplayName = "Elena Vance",
            status = if (state.swappedLines) CallStatus.HOLDING else if (state.isHeld) CallStatus.HOLDING else CallStatus.ACTIVE,
            connectTimeMillis = 0L,
            isIncoming = false,
            isConference = false,
            canHold = true,
            canSwap = true,
            canMerge = true,
            canMute = true,
            accountLabel = "SIM 1",
            disconnectReason = null,
            presentationRestricted = false,
            previewPortraitRes = R.drawable.img_preview_elena_1797244808017,
        )
        val marcus = ActiveCallModel(
            id = "demo_multi_marcus",
            number = "+1 (415) 555-0148",
            callerDisplayName = "Marcus Chen",
            status = if (!state.swappedLines) CallStatus.HOLDING else if (state.isHeld) CallStatus.HOLDING else CallStatus.ACTIVE,
            connectTimeMillis = 0L,
            isIncoming = true,
            isConference = false,
            canHold = true,
            canSwap = true,
            canMerge = true,
            canMute = true,
            accountLabel = "SIM 2",
            disconnectReason = null,
            presentationRestricted = false,
            previewPortraitRes = R.drawable.img_preview_marcus_1797244807635,
        )
        return if (state.swappedLines) marcus to elena else elena to marcus
    }

    fun conferenceCall(state: CallPreviewSessionState): ActiveCallModel = ActiveCallModel(
        id = "demo_conference_1",
        number = "",
        callerDisplayName = "Conference Call",
        status = if (state.isHeld) CallStatus.HOLDING else CallStatus.ACTIVE,
        connectTimeMillis = 0L,
        isIncoming = false,
        isConference = true,
        canHold = true,
        canSwap = false,
        canMerge = false,
        canMute = true,
        accountLabel = "SIM 1 · HD",
        disconnectReason = null,
        presentationRestricted = false,
        conferenceParticipants = state.conferenceParticipants,
        previewPortraitRes = state.conferenceParticipants.firstOrNull()?.previewPortraitRes
            ?: R.drawable.img_preview_elena_1797244808017,
    )
}
