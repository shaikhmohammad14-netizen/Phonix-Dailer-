package com.example

import com.example.platform.notifications.CallNotificationManager
import com.example.telecom.ActiveCallModel
import com.example.telecom.AudioRoute
import com.example.telecom.AudioRouteController
import com.example.telecom.CallAudioSnapshot
import com.example.telecom.CallScreenPhase
import com.example.telecom.CallStateMapper
import com.example.telecom.CallStatus
import com.example.telecom.ConferenceParticipant
import com.example.telecom.EndedCallSummary
import com.example.telecom.TelecomCallSnapshot
import com.example.ui.call.formatCallElapsed
import com.example.ui.callpreview.CallPreviewDemoData
import com.example.ui.callpreview.CallPreviewScreenType
import com.example.ui.callpreview.CallPreviewSessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallUiPhaseAndPreviewTest {

    private fun sampleCall(
        id: String,
        status: CallStatus,
        isIncoming: Boolean = false,
        isConference: Boolean = false,
        participants: List<ConferenceParticipant> = emptyList(),
    ) = ActiveCallModel(
        id = id,
        number = "+14155550101",
        callerDisplayName = "Caller $id",
        status = status,
        connectTimeMillis = 1_000L,
        isIncoming = isIncoming,
        isConference = isConference,
        canHold = true,
        canSwap = true,
        canMerge = true,
        canMute = true,
        accountLabel = "SIM 1",
        disconnectReason = null,
        presentationRestricted = false,
        conferenceParticipants = participants,
    )

    @Test
    fun resolveCallScreenPhase_coversAllSevenLiveAndEndedPhasesPlusNone() {
        // NONE
        assertEquals(CallScreenPhase.NONE, CallStateMapper.resolveCallScreenPhase(TelecomCallSnapshot()))

        // 1. INCOMING
        val incoming = sampleCall("1", CallStatus.RINGING, isIncoming = true)
        assertEquals(
            CallScreenPhase.INCOMING,
            CallStateMapper.resolveCallScreenPhase(
                TelecomCallSnapshot(primaryCall = incoming, allCalls = listOf(incoming)),
            ),
        )

        // 2. OUTGOING
        val outgoing = sampleCall("2", CallStatus.DIALING)
        assertEquals(
            CallScreenPhase.OUTGOING,
            CallStateMapper.resolveCallScreenPhase(
                TelecomCallSnapshot(primaryCall = outgoing, allCalls = listOf(outgoing)),
            ),
        )

        // 3. ACTIVE
        val active = sampleCall("3", CallStatus.ACTIVE)
        assertEquals(
            CallScreenPhase.ACTIVE,
            CallStateMapper.resolveCallScreenPhase(
                TelecomCallSnapshot(primaryCall = active, allCalls = listOf(active)),
            ),
        )

        // 4. CALL_WAITING (ringing while another line is active/held)
        assertEquals(
            CallScreenPhase.CALL_WAITING,
            CallStateMapper.resolveCallScreenPhase(
                TelecomCallSnapshot(
                    primaryCall = active,
                    waitingCall = incoming,
                    allCalls = listOf(active, incoming),
                ),
            ),
        )

        // 5. MULTIPLE_CALLS (two live non-conference lines)
        val held = sampleCall("4", CallStatus.HOLDING)
        assertEquals(
            CallScreenPhase.MULTIPLE_CALLS,
            CallStateMapper.resolveCallScreenPhase(
                TelecomCallSnapshot(
                    primaryCall = active,
                    secondaryCall = held,
                    allCalls = listOf(active, held),
                ),
            ),
        )

        // 6. CONFERENCE
        val conference = sampleCall(
            id = "5",
            status = CallStatus.ACTIVE,
            isConference = true,
            participants = listOf(
                ConferenceParticipant("c1", "+10001", "A", canSeparate = true, canDisconnect = true),
                ConferenceParticipant("c2", "+10002", "B", canSeparate = true, canDisconnect = true),
            ),
        )
        assertEquals(
            CallScreenPhase.CONFERENCE,
            CallStateMapper.resolveCallScreenPhase(
                TelecomCallSnapshot(primaryCall = conference, allCalls = listOf(conference)),
            ),
        )

        // 7. CALL_ENDED (no live calls, summary present)
        val summary = EndedCallSummary(
            callerDisplayName = "Caller 3",
            number = "+14155550101",
            durationSeconds = 95L,
            accountLabel = "SIM 1",
            disconnectReason = "Local disconnect",
        )
        assertEquals(
            CallScreenPhase.CALL_ENDED,
            CallStateMapper.resolveCallScreenPhase(
                TelecomCallSnapshot(endedCallSummary = summary),
            ),
        )
    }

    @Test
    fun previewStudioSession_navigatesAllSevenScreensAndSimulatesFlowsWithoutTelecom() {
        assertEquals(7, CallPreviewScreenType.entries.size)

        var state = CallPreviewSessionState()
        assertEquals(CallPreviewScreenType.INCOMING, state.currentScreen)

        // Cycle forward through all 7 screens and wrap back to INCOMING
        val visited = mutableListOf(state.currentScreen)
        repeat(CallPreviewScreenType.entries.size) {
            state = state.nextScreen()
            visited.add(state.currentScreen)
        }
        assertEquals(CallPreviewScreenType.INCOMING, visited.last())
        assertEquals(7, visited.dropLast(1).toSet().size)

        // Previous screen wraps from INCOMING -> CALL_ENDED
        assertEquals(CallPreviewScreenType.CALL_ENDED, CallPreviewSessionState().previousScreen().currentScreen)

        // Interactive simulated transitions
        state = CallPreviewSessionState().answerIncoming()
        assertEquals(CallPreviewScreenType.ACTIVE, state.currentScreen)

        state = state.toggleMute().toggleSpeaker().toggleHold()
        assertTrue(state.isMuted)
        assertEquals(AudioRoute.SPEAKER, state.activeRoute)
        assertTrue(state.isHeld)

        // Call waiting -> Hold & Answer -> Multiple Calls -> Merge -> Conference
        state = state.selectScreen(CallPreviewScreenType.CALL_WAITING).holdAndAnswerWaiting()
        assertEquals(CallPreviewScreenType.MULTIPLE_CALLS, state.currentScreen)
        assertTrue(state.swappedLines)

        state = state.mergeToConference()
        assertEquals(CallPreviewScreenType.CONFERENCE, state.currentScreen)
        assertEquals(3, state.conferenceParticipants.size)

        // Removing one participant keeps conference with 2; removing another drops to ACTIVE
        val firstId = state.conferenceParticipants.first().id
        state = state.removeParticipant(firstId)
        assertEquals(CallPreviewScreenType.CONFERENCE, state.currentScreen)
        assertEquals(2, state.conferenceParticipants.size)

        val secondId = state.conferenceParticipants.first().id
        state = state.removeParticipant(secondId)
        assertEquals(CallPreviewScreenType.ACTIVE, state.currentScreen)

        // Ending call transitions to CALL_ENDED; Call Back transitions to OUTGOING
        state = state.endCall("Call ended normally", durationSeconds = 180L)
        assertEquals(CallPreviewScreenType.CALL_ENDED, state.currentScreen)
        assertEquals(180L, state.endedSummary.durationSeconds)

        state = state.callBackFromEnded()
        assertEquals(CallPreviewScreenType.OUTGOING, state.currentScreen)
        assertFalse(state.isMuted)

        // Verify demo models stay isolated and non-empty
        assertEquals(2, CallPreviewDemoData.demoAccounts.size)
        assertEquals("04:24", formatCallElapsed(264L))
        assertEquals("1:02:05", formatCallElapsed(3725L))
    }

    @Test
    fun callNotificationStyle_requiresIncomingAndFullScreenIntentForCallStyle() {
        assertTrue(CallNotificationManager.shouldUseIncomingCallStyle(isIncoming = true, canUseFullScreenIntent = true))
        assertFalse(CallNotificationManager.shouldUseIncomingCallStyle(isIncoming = true, canUseFullScreenIntent = false))
        assertFalse(CallNotificationManager.shouldUseIncomingCallStyle(isIncoming = false, canUseFullScreenIntent = true))
        assertFalse(CallNotificationManager.shouldUseIncomingCallStyle(isIncoming = false, canUseFullScreenIntent = false))

        // Ongoing CallStyle (native green status-bar chip) must ONLY be used when promoted to foreground service
        assertTrue(CallNotificationManager.shouldUseOngoingCallStyle(isIncoming = false, forForegroundService = true))
        assertFalse(CallNotificationManager.shouldUseOngoingCallStyle(isIncoming = false, forForegroundService = false))
        assertFalse(CallNotificationManager.shouldUseOngoingCallStyle(isIncoming = true, forForegroundService = true))
    }

    @Test
    fun speakerToggleTarget_restoresBluetoothOrHeadsetBeforeEarpiece() {
        val btConnectedOnSpeaker = CallAudioSnapshot(
            activeRoute = AudioRoute.SPEAKER,
            supportedRoutes = setOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER, AudioRoute.BLUETOOTH),
        )
        assertEquals(AudioRoute.BLUETOOTH, AudioRouteController.resolveSpeakerToggleTarget(btConnectedOnSpeaker))

        val wiredConnectedOnSpeaker = CallAudioSnapshot(
            activeRoute = AudioRoute.SPEAKER,
            supportedRoutes = setOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER, AudioRoute.WIRED_HEADSET),
        )
        assertEquals(AudioRoute.WIRED_HEADSET, AudioRouteController.resolveSpeakerToggleTarget(wiredConnectedOnSpeaker))

        val earpieceOnlyOnSpeaker = CallAudioSnapshot(
            activeRoute = AudioRoute.SPEAKER,
            supportedRoutes = setOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER),
        )
        assertEquals(AudioRoute.EARPIECE, AudioRouteController.resolveSpeakerToggleTarget(earpieceOnlyOnSpeaker))

        val currentlyEarpiece = CallAudioSnapshot(
            activeRoute = AudioRoute.EARPIECE,
            supportedRoutes = setOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER),
        )
        assertEquals(AudioRoute.SPEAKER, AudioRouteController.resolveSpeakerToggleTarget(currentlyEarpiece))
    }
}
