package com.example

import android.telecom.Call
import android.telecom.CallAudioState
import com.example.telecom.AudioRoute
import com.example.telecom.AudioRouteController
import com.example.telecom.CallStateMapper
import com.example.telecom.CallStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelecomMappingTest {

    @Test
    fun mapTelecomState_mapsAllPlatformCallStatesAccurately() {
        assertEquals(CallStatus.NEW, CallStateMapper.mapTelecomState(Call.STATE_NEW))
        assertEquals(CallStatus.DIALING, CallStateMapper.mapTelecomState(Call.STATE_DIALING))
        assertEquals(CallStatus.RINGING, CallStateMapper.mapTelecomState(Call.STATE_RINGING))
        assertEquals(CallStatus.HOLDING, CallStateMapper.mapTelecomState(Call.STATE_HOLDING))
        assertEquals(CallStatus.ACTIVE, CallStateMapper.mapTelecomState(Call.STATE_ACTIVE))
        assertEquals(CallStatus.DISCONNECTING, CallStateMapper.mapTelecomState(Call.STATE_DISCONNECTING))
        assertEquals(CallStatus.DISCONNECTED, CallStateMapper.mapTelecomState(Call.STATE_DISCONNECTED))
        assertEquals(CallStatus.CONNECTING, CallStateMapper.mapTelecomState(Call.STATE_CONNECTING))
        assertEquals(CallStatus.SELECT_PHONE_ACCOUNT, CallStateMapper.mapTelecomState(Call.STATE_SELECT_PHONE_ACCOUNT))
        assertEquals(CallStatus.UNKNOWN, CallStateMapper.mapTelecomState(9999))
    }

    @Test
    fun callPhasePredicates_classifyIncomingOutgoingAndOngoingProperly() {
        assertTrue(CallStateMapper.isIncomingState(CallStatus.RINGING))
        assertFalse(CallStateMapper.isIncomingState(CallStatus.ACTIVE))

        assertTrue(CallStateMapper.isOutgoingPreConnect(CallStatus.DIALING))
        assertTrue(CallStateMapper.isOutgoingPreConnect(CallStatus.CONNECTING))
        assertTrue(CallStateMapper.isOutgoingPreConnect(CallStatus.SELECT_PHONE_ACCOUNT))
        assertFalse(CallStateMapper.isOutgoingPreConnect(CallStatus.ACTIVE))

        assertTrue(CallStateMapper.isOngoingLiveCall(CallStatus.ACTIVE))
        assertTrue(CallStateMapper.isOngoingLiveCall(CallStatus.HOLDING))
        assertFalse(CallStateMapper.isOngoingLiveCall(CallStatus.DISCONNECTED))
    }

    @Test
    fun audioRouteMapping_roundTripsAllSupportedRoutes() {
        AudioRoute.entries.forEach { route ->
            val mask = AudioRouteController.toTelecomRoute(route)
            assertEquals(route, AudioRouteController.mapRoute(mask))
        }
        assertEquals(AudioRoute.EARPIECE, AudioRouteController.mapRoute(CallAudioState.ROUTE_EARPIECE))
        assertEquals(AudioRoute.SPEAKER, AudioRouteController.mapRoute(CallAudioState.ROUTE_SPEAKER))
        assertEquals(AudioRoute.BLUETOOTH, AudioRouteController.mapRoute(CallAudioState.ROUTE_BLUETOOTH))
        assertEquals(AudioRoute.WIRED_HEADSET, AudioRouteController.mapRoute(CallAudioState.ROUTE_WIRED_HEADSET))
    }
}
