package com.example.telecom

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.PhoneAccountHandle
import android.telecom.VideoProfile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TelecomCallSnapshot(
    val serviceBound: Boolean = false,
    val primaryCall: ActiveCallModel? = null,
    val secondaryCall: ActiveCallModel? = null,
    val allCalls: List<ActiveCallModel> = emptyList(),
    val audioState: CallAudioSnapshot = CallAudioSnapshot(),
    val lastDisconnectMessage: String? = null,
)

/**
 * Single source of truth connecting PhonixInCallService to CallActivity and MainViewModel.
 * Reflects only authentic Android Telecom Call states — never simulates calls or timers.
 */
object CallController {

    private var boundService: InCallService? = null
    private val callIdCounter = AtomicInteger(1)
    private val callsById = ConcurrentHashMap<String, Call>()
    private val idsByCall = ConcurrentHashMap<Call, String>()
    private val callbacksByCall = ConcurrentHashMap<Call, Call.Callback>()
    private var accountLabelResolver: ((PhoneAccountHandle?) -> String?)? = null
    private var contactNameResolver: ((String) -> String?)? = null
    private var onSnapshotUpdatedListener: ((TelecomCallSnapshot) -> Unit)? = null

    private val _snapshot = MutableStateFlow(TelecomCallSnapshot())
    val snapshot: StateFlow<TelecomCallSnapshot> = _snapshot.asStateFlow()

    fun configureResolvers(
        accountResolver: (PhoneAccountHandle?) -> String?,
        contactResolver: (String) -> String?,
    ) {
        accountLabelResolver = accountResolver
        contactNameResolver = contactResolver
    }

    fun setSnapshotListener(listener: ((TelecomCallSnapshot) -> Unit)?) {
        onSnapshotUpdatedListener = listener
    }

    fun onServiceBound(service: InCallService) {
        boundService = service
        val audioSnapshot = AudioRouteController.fromCallAudioState(service.callAudioState)
        _snapshot.update { it.copy(serviceBound = true, audioState = audioSnapshot) }
        service.calls?.forEach { existingCall ->
            onCallAdded(existingCall)
        }
        publishSnapshot()
    }

    fun onServiceUnbound(service: InCallService) {
        if (boundService === service) {
            boundService = null
        }
        callbacksByCall.forEach { (call, callback) ->
            runCatching { call.unregisterCallback(callback) }
        }
        callbacksByCall.clear()
        callsById.clear()
        idsByCall.clear()
        _snapshot.value = TelecomCallSnapshot(serviceBound = false)
        onSnapshotUpdatedListener?.invoke(_snapshot.value)
    }

    fun onCallAdded(call: Call) {
        if (idsByCall.containsKey(call)) {
            publishSnapshot()
            return
        }
        val id = "call_${callIdCounter.getAndIncrement()}"
        idsByCall[call] = id
        callsById[id] = call

        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                publishSnapshot()
            }

            override fun onDetailsChanged(call: Call, details: Call.Details) {
                publishSnapshot()
            }

            override fun onCallDestroyed(call: Call) {
                onCallRemoved(call)
            }
        }
        callbacksByCall[call] = callback
        call.registerCallback(callback)
        publishSnapshot()
    }

    fun onCallRemoved(call: Call) {
        val disconnectNote = call.details?.disconnectCause?.label?.toString()?.takeIf { it.isNotBlank() }
        callbacksByCall.remove(call)?.let { cb ->
            runCatching { call.unregisterCallback(cb) }
        }
        val id = idsByCall.remove(call)
        if (id != null) {
            callsById.remove(id)
        }
        publishSnapshot(lastDisconnectMessage = disconnectNote)
    }

    fun onCallAudioStateChanged(audioState: CallAudioState?) {
        val mapped = AudioRouteController.fromCallAudioState(audioState)
        _snapshot.update { it.copy(audioState = mapped) }
        onSnapshotUpdatedListener?.invoke(_snapshot.value)
    }

    fun answerCall(callId: String? = null) {
        val target = resolveCall(callId) ?: return
        runCatching { target.answer(VideoProfile.STATE_AUDIO_ONLY) }
    }

    fun rejectCall(callId: String? = null, rejectWithMessage: Boolean = false, message: String? = null) {
        val target = resolveCall(callId) ?: return
        runCatching { target.reject(rejectWithMessage, message) }
    }

    fun disconnectCall(callId: String? = null) {
        val target = resolveCall(callId) ?: return
        runCatching { target.disconnect() }
    }

    fun toggleHold(callId: String? = null) {
        val target = resolveCall(callId) ?: return
        val model = _snapshot.value.allCalls.firstOrNull { it.id == idsByCall[target] } ?: return
        if (!model.canHold) return
        runCatching {
            if (model.status == CallStatus.HOLDING) {
                target.unhold()
            } else if (model.status == CallStatus.ACTIVE) {
                target.hold()
            }
        }
    }

    fun swapCalls() {
        val primary = resolveCall(_snapshot.value.primaryCall?.id) ?: return
        val secondary = resolveCall(_snapshot.value.secondaryCall?.id)
        runCatching {
            if (_snapshot.value.primaryCall?.canSwap == true) {
                primary.swapConference()
            } else if (secondary != null) {
                if (_snapshot.value.secondaryCall?.status == CallStatus.HOLDING) {
                    secondary.unhold()
                } else {
                    primary.hold()
                }
            }
        }
    }

    fun mergeCalls() {
        val primary = resolveCall(_snapshot.value.primaryCall?.id) ?: return
        val secondary = resolveCall(_snapshot.value.secondaryCall?.id) ?: return
        runCatching { primary.conference(secondary) }
    }

    fun setMuted(muted: Boolean) {
        runCatching { boundService?.setMuted(muted) }
    }

    fun toggleMute() {
        setMuted(!_snapshot.value.audioState.isMuted)
    }

    fun setAudioRoute(route: AudioRoute) {
        val service = boundService ?: return
        if (route !in _snapshot.value.audioState.supportedRoutes) return
        runCatching {
            @Suppress("DEPRECATION")
            service.setAudioRoute(AudioRouteController.toTelecomRoute(route))
        }
    }

    fun toggleSpeaker() {
        val current = _snapshot.value.audioState
        val next = if (current.activeRoute == AudioRoute.SPEAKER) {
            if (AudioRoute.BLUETOOTH in current.supportedRoutes) {
                AudioRoute.BLUETOOTH
            } else if (AudioRoute.WIRED_HEADSET in current.supportedRoutes) {
                AudioRoute.WIRED_HEADSET
            } else {
                AudioRoute.EARPIECE
            }
        } else {
            AudioRoute.SPEAKER
        }
        setAudioRoute(next)
    }

    fun playDtmf(digit: Char, callId: String? = null) {
        val target = resolveCall(callId) ?: return
        runCatching {
            target.playDtmfTone(digit)
            target.stopDtmfTone()
        }
    }

    fun selectPhoneAccount(handle: PhoneAccountHandle, setDefault: Boolean = false, callId: String? = null) {
        val target = resolveCall(callId) ?: return
        runCatching { target.phoneAccountSelected(handle, setDefault) }
    }

    private fun resolveCall(callId: String?): Call? {
        if (callId != null) return callsById[callId]
        val primaryId = _snapshot.value.primaryCall?.id ?: return callsById.values.firstOrNull()
        return callsById[primaryId]
    }

    private fun publishSnapshot(lastDisconnectMessage: String? = null) {
        val models = callsById.entries.map { (id, call) ->
            val rawNumber = call.details?.handle?.schemeSpecificPart.orEmpty()
            val resolvedName = rawNumber.takeIf { it.isNotBlank() }?.let { num ->
                runCatching { contactNameResolver?.invoke(num) }.getOrNull()
            }
            val accountLabel = runCatching {
                accountLabelResolver?.invoke(call.details?.accountHandle)
            }.getOrNull()
            CallStateMapper.fromTelecomCall(
                call = call,
                callId = id,
                resolvedContactName = resolvedName,
                accountLabel = accountLabel,
            )
        }.sortedBy { model ->
            when (model.status) {
                CallStatus.RINGING -> 0
                CallStatus.ACTIVE -> 1
                CallStatus.DIALING, CallStatus.CONNECTING, CallStatus.SELECT_PHONE_ACCOUNT -> 2
                CallStatus.HOLDING -> 3
                else -> 4
            }
        }

        val updated = _snapshot.value.copy(
            serviceBound = boundService != null,
            primaryCall = models.firstOrNull(),
            secondaryCall = models.getOrNull(1),
            allCalls = models,
            lastDisconnectMessage = lastDisconnectMessage ?: _snapshot.value.lastDisconnectMessage,
        )
        _snapshot.value = updated
        onSnapshotUpdatedListener?.invoke(updated)
    }
}
