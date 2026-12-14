package com.example.telecom

import android.os.Build
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import androidx.annotation.RequiresApi

enum class AudioRoute {
    EARPIECE,
    SPEAKER,
    WIRED_HEADSET,
    BLUETOOTH,
}

data class CallAudioSnapshot(
    val isMuted: Boolean = false,
    val activeRoute: AudioRoute = AudioRoute.EARPIECE,
    val supportedRoutes: Set<AudioRoute> = setOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER),
    val bluetoothDeviceNames: List<String> = emptyList(),
)

/**
 * Maps both modern Android 14+ CallEndpoint APIs and legacy CallAudioState (API 24–33)
 * into a single immutable CallAudioSnapshot without requiring BLUETOOTH_CONNECT permission.
 */
object AudioRouteController {

    fun fromCallAudioState(audioState: CallAudioState?): CallAudioSnapshot {
        if (audioState == null) return CallAudioSnapshot()
        val mask = audioState.supportedRouteMask
        val routes = buildSet {
            if ((mask and CallAudioState.ROUTE_EARPIECE) != 0) add(AudioRoute.EARPIECE)
            if ((mask and CallAudioState.ROUTE_SPEAKER) != 0) add(AudioRoute.SPEAKER)
            if ((mask and CallAudioState.ROUTE_WIRED_HEADSET) != 0) add(AudioRoute.WIRED_HEADSET)
            if ((mask and CallAudioState.ROUTE_BLUETOOTH) != 0) add(AudioRoute.BLUETOOTH)
        }.ifEmpty { setOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER) }

        return CallAudioSnapshot(
            isMuted = audioState.isMuted,
            activeRoute = mapRoute(audioState.route),
            supportedRoutes = routes,
            bluetoothDeviceNames = emptyList(),
        )
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    fun fromCallEndpoints(
        currentEndpoint: CallEndpoint?,
        availableEndpoints: List<CallEndpoint>,
        isMuted: Boolean,
    ): CallAudioSnapshot {
        val routes = buildSet {
            availableEndpoints.forEach { endpoint ->
                mapEndpointType(endpoint.endpointType)?.let { add(it) }
            }
            currentEndpoint?.let { mapEndpointType(it.endpointType)?.let { r -> add(r) } }
        }.ifEmpty { setOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER) }

        val active = currentEndpoint?.let { mapEndpointType(it.endpointType) } ?: AudioRoute.EARPIECE

        val btNames = availableEndpoints
            .filter { it.endpointType == CallEndpoint.TYPE_BLUETOOTH }
            .mapNotNull { it.endpointName.toString().trim().takeIf { name -> name.isNotEmpty() } }
            .distinct()

        return CallAudioSnapshot(
            isMuted = isMuted,
            activeRoute = active,
            supportedRoutes = routes,
            bluetoothDeviceNames = btNames,
        )
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    fun mapEndpointType(endpointType: Int): AudioRoute? = when (endpointType) {
        CallEndpoint.TYPE_EARPIECE -> AudioRoute.EARPIECE
        CallEndpoint.TYPE_SPEAKER -> AudioRoute.SPEAKER
        CallEndpoint.TYPE_WIRED_HEADSET -> AudioRoute.WIRED_HEADSET
        CallEndpoint.TYPE_BLUETOOTH -> AudioRoute.BLUETOOTH
        else -> null
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    fun toEndpointType(route: AudioRoute): Int = when (route) {
        AudioRoute.EARPIECE -> CallEndpoint.TYPE_EARPIECE
        AudioRoute.SPEAKER -> CallEndpoint.TYPE_SPEAKER
        AudioRoute.WIRED_HEADSET -> CallEndpoint.TYPE_WIRED_HEADSET
        AudioRoute.BLUETOOTH -> CallEndpoint.TYPE_BLUETOOTH
    }

    fun mapRoute(telecomRoute: Int): AudioRoute = when (telecomRoute) {
        CallAudioState.ROUTE_SPEAKER -> AudioRoute.SPEAKER
        CallAudioState.ROUTE_WIRED_HEADSET -> AudioRoute.WIRED_HEADSET
        CallAudioState.ROUTE_BLUETOOTH -> AudioRoute.BLUETOOTH
        else -> AudioRoute.EARPIECE
    }

    fun toTelecomRoute(route: AudioRoute): Int = when (route) {
        AudioRoute.EARPIECE -> CallAudioState.ROUTE_EARPIECE
        AudioRoute.SPEAKER -> CallAudioState.ROUTE_SPEAKER
        AudioRoute.WIRED_HEADSET -> CallAudioState.ROUTE_WIRED_HEADSET
        AudioRoute.BLUETOOTH -> CallAudioState.ROUTE_BLUETOOTH
    }

    /**
     * Resolves the proper target route when tapping the Speaker toggle button:
     * turning Speaker OFF returns to Bluetooth or Wired Headset if available, otherwise Earpiece.
     */
    fun resolveSpeakerToggleTarget(audioState: CallAudioSnapshot): AudioRoute {
        return if (audioState.activeRoute == AudioRoute.SPEAKER) {
            when {
                AudioRoute.BLUETOOTH in audioState.supportedRoutes -> AudioRoute.BLUETOOTH
                AudioRoute.WIRED_HEADSET in audioState.supportedRoutes -> AudioRoute.WIRED_HEADSET
                else -> AudioRoute.EARPIECE
            }
        } else {
            AudioRoute.SPEAKER
        }
    }
}
