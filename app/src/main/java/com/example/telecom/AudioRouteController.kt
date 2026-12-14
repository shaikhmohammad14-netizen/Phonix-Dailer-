package com.example.telecom

import android.os.Build
import android.telecom.CallAudioState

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

        val active = mapRoute(audioState.route)
        val btNames = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                audioState.supportedBluetoothDevices.mapNotNull { device ->
                    runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() }
                }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        return CallAudioSnapshot(
            isMuted = audioState.isMuted,
            activeRoute = active,
            supportedRoutes = routes,
            bluetoothDeviceNames = btNames,
        )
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
}
