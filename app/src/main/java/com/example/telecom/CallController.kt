package com.example.telecom

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.OutcomeReceiver
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.CallEndpointException
import android.telecom.InCallService
import android.telecom.PhoneAccountHandle
import android.telecom.VideoProfile
import androidx.annotation.RequiresApi
import com.example.data.contacts.ContactsRepository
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
    val waitingCall: ActiveCallModel? = null,
    val allCalls: List<ActiveCallModel> = emptyList(),
    val audioState: CallAudioSnapshot = CallAudioSnapshot(),
    val endedCallSummary: EndedCallSummary? = null,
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
    private val activeStartTimeByCallId = ConcurrentHashMap<String, Long>()
    private var accountLabelResolver: ((PhoneAccountHandle?) -> String?)? = null
    private var contactInfoResolver: ((String) -> ContactsRepository.CallerLookupResult)? = null
    private var onSnapshotUpdatedListener: ((TelecomCallSnapshot) -> Unit)? = null

    // Android 14+ CallEndpoint state (kept as Any? / List<Any> for API 24-33 class verification safety)
    private var currentEndpointApi34: Any? = null
    private var availableEndpointsApi34: List<Any> = emptyList()
    private var isMutedApi34: Boolean = false

    // Main-thread handler for proper 180ms DTMF tone duration before stopDtmfTone()
    private val dtmfHandler: Handler by lazy { Handler(Looper.getMainLooper()) }
    private var pendingDtmfStop: Runnable? = null

    private val _snapshot = MutableStateFlow(TelecomCallSnapshot())
    val snapshot: StateFlow<TelecomCallSnapshot> = _snapshot.asStateFlow()

    fun hasLiveCall(): Boolean = _snapshot.value.allCalls.any { it.status != CallStatus.DISCONNECTED }

    fun configureResolvers(
        accountResolver: (PhoneAccountHandle?) -> String?,
        contactInfoResolver: (String) -> ContactsRepository.CallerLookupResult,
    ) {
        accountLabelResolver = accountResolver
        this.contactInfoResolver = contactInfoResolver
    }

    fun setSnapshotListener(listener: ((TelecomCallSnapshot) -> Unit)?) {
        onSnapshotUpdatedListener = listener
    }

    fun onServiceBound(service: InCallService) {
        boundService = service
        val audioSnapshot = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val current = service.currentCallEndpoint
            currentEndpointApi34 = current
            AudioRouteController.fromCallEndpoints(
                currentEndpoint = current,
                availableEndpoints = availableEndpointsApi34.filterIsInstance<CallEndpoint>(),
                isMuted = isMutedApi34,
            )
        } else {
            @Suppress("DEPRECATION")
            AudioRouteController.fromCallAudioState(service.callAudioState)
        }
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
        pendingDtmfStop?.let { dtmfHandler.removeCallbacks(it) }
        pendingDtmfStop = null
        currentEndpointApi34 = null
        availableEndpointsApi34 = emptyList()
        isMutedApi34 = false

        callbacksByCall.forEach { (call, callback) ->
            runCatching { call.unregisterCallback(callback) }
        }
        callbacksByCall.clear()
        callsById.clear()
        idsByCall.clear()
        activeStartTimeByCallId.clear()
        val preservedEnded = _snapshot.value.endedCallSummary
        _snapshot.value = TelecomCallSnapshot(
            serviceBound = false,
            endedCallSummary = preservedEnded,
            lastDisconnectMessage = _snapshot.value.lastDisconnectMessage,
        )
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

            override fun onChildrenChanged(call: Call, children: MutableList<Call>) {
                publishSnapshot()
            }

            override fun onParentChanged(call: Call, parent: Call?) {
                publishSnapshot()
            }

            override fun onCallDestroyed(call: Call) {
                onCallRemoved(call)
            }
        }
        callbacksByCall[call] = callback
        call.registerCallback(callback)
        publishSnapshot(clearEndedSummary = true)
    }

    fun onCallRemoved(call: Call) {
        val disconnectNote = call.details?.disconnectCause?.label?.toString()?.takeIf { it.isNotBlank() }
            ?: call.details?.disconnectCause?.reason?.takeIf { it.isNotBlank() }
        val removedId = idsByCall[call]
        val previousModel = _snapshot.value.allCalls.firstOrNull { it.id == removedId }

        callbacksByCall.remove(call)?.let { cb ->
            runCatching { call.unregisterCallback(cb) }
        }
        val id = idsByCall.remove(call)
        if (id != null) {
            callsById.remove(id)
            activeStartTimeByCallId.remove(id)
        }

        val remainingTopLevel = callsById.values.filter { it.parent == null }
        val endedSummary = if (remainingTopLevel.isEmpty() && previousModel != null) {
            val durationSeconds = if (previousModel.connectTimeMillis > 0L) {
                ((System.currentTimeMillis() - previousModel.connectTimeMillis) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            }
            EndedCallSummary(
                callerDisplayName = previousModel.callerDisplayName,
                number = previousModel.number,
                photoUri = previousModel.photoUri,
                durationSeconds = durationSeconds,
                accountLabel = previousModel.accountLabel,
                disconnectReason = disconnectNote ?: previousModel.disconnectReason,
                presentationRestricted = previousModel.presentationRestricted,
            )
        } else {
            null
        }

        publishSnapshot(
            lastDisconnectMessage = disconnectNote,
            newEndedSummary = endedSummary,
        )
    }

    fun clearEndedCallSummary() {
        _snapshot.update { it.copy(endedCallSummary = null) }
    }

    fun onCallAudioStateChanged(audioState: CallAudioState?) {
        val mapped = AudioRouteController.fromCallAudioState(audioState)
        _snapshot.update { it.copy(audioState = mapped) }
        onSnapshotUpdatedListener?.invoke(_snapshot.value)
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    fun onCallEndpointChanged(endpoint: CallEndpoint) {
        currentEndpointApi34 = endpoint
        publishApi34AudioSnapshot()
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    fun onAvailableCallEndpointsChanged(endpoints: List<CallEndpoint>) {
        availableEndpointsApi34 = endpoints
        publishApi34AudioSnapshot()
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    fun onMuteStateChanged(isMuted: Boolean) {
        isMutedApi34 = isMuted
        publishApi34AudioSnapshot()
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun publishApi34AudioSnapshot() {
        val mapped = AudioRouteController.fromCallEndpoints(
            currentEndpoint = currentEndpointApi34 as? CallEndpoint,
            availableEndpoints = availableEndpointsApi34.filterIsInstance<CallEndpoint>(),
            isMuted = isMutedApi34,
        )
        _snapshot.update { it.copy(audioState = mapped) }
        onSnapshotUpdatedListener?.invoke(_snapshot.value)
    }

    fun answerCall(callId: String? = null) {
        val target = resolveCall(callId) ?: return
        runCatching { target.answer(VideoProfile.STATE_AUDIO_ONLY) }
    }

    fun answerWaitingAndHoldCurrent() {
        val current = _snapshot.value
        val waitingId = current.waitingCall?.id ?: return
        val ongoingId = current.allCalls.firstOrNull { CallStateMapper.isOngoingLiveCall(it.status) }?.id
        if (ongoingId != null) {
            callsById[ongoingId]?.let { activeCall ->
                if (current.allCalls.firstOrNull { it.id == ongoingId }?.status == CallStatus.ACTIVE) {
                    runCatching { activeCall.hold() }
                }
            }
        }
        callsById[waitingId]?.let { waiting ->
            runCatching { waiting.answer(VideoProfile.STATE_AUDIO_ONLY) }
        }
    }

    fun endCurrentAndAnswerWaiting() {
        val current = _snapshot.value
        val waitingId = current.waitingCall?.id ?: return
        val ongoingId = current.allCalls.firstOrNull { CallStateMapper.isOngoingLiveCall(it.status) }?.id
        if (ongoingId != null) {
            callsById[ongoingId]?.let { activeCall ->
                runCatching { activeCall.disconnect() }
            }
        }
        callsById[waitingId]?.let { waiting ->
            runCatching { waiting.answer(VideoProfile.STATE_AUDIO_ONLY) }
        }
    }

    fun rejectCall(callId: String? = null, rejectWithMessage: Boolean = false, message: String? = null) {
        val target = resolveCall(callId) ?: return
        runCatching { target.reject(rejectWithMessage, message) }
    }

    fun disconnectCall(callId: String? = null) {
        val target = resolveCall(callId) ?: return
        runCatching { target.disconnect() }
    }

    fun separateConferenceParticipant(participantId: String) {
        val child = callsById[participantId] ?: return
        runCatching { child.splitFromConference() }
    }

    fun disconnectConferenceParticipant(participantId: String) {
        val child = callsById[participantId] ?: return
        runCatching { child.disconnect() }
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val targetType = AudioRouteController.toEndpointType(route)
            val targetEndpoint = availableEndpointsApi34
                .filterIsInstance<CallEndpoint>()
                .firstOrNull { it.endpointType == targetType }
            if (targetEndpoint != null) {
                runCatching {
                    service.requestCallEndpointChange(
                        targetEndpoint,
                        service.mainExecutor,
                        object : OutcomeReceiver<Void, CallEndpointException> {
                            override fun onResult(result: Void?) = Unit
                            override fun onError(error: CallEndpointException) = Unit
                        },
                    )
                }
                return
            }
        }

        runCatching {
            @Suppress("DEPRECATION")
            service.setAudioRoute(AudioRouteController.toTelecomRoute(route))
        }
    }

    fun toggleSpeaker() {
        val next = AudioRouteController.resolveSpeakerToggleTarget(_snapshot.value.audioState)
        setAudioRoute(next)
    }

    fun playDtmf(digit: Char, callId: String? = null) {
        val target = resolveCall(callId) ?: return
        runCatching {
            pendingDtmfStop?.let { dtmfHandler.removeCallbacks(it) }
            target.stopDtmfTone()
            target.playDtmfTone(digit)
            val stopRunnable = Runnable {
                runCatching { target.stopDtmfTone() }
            }
            pendingDtmfStop = stopRunnable
            dtmfHandler.postDelayed(stopRunnable, DTMF_TONE_DURATION_MS)
        }
    }

    private const val DTMF_TONE_DURATION_MS = 180L

    fun selectPhoneAccount(handle: PhoneAccountHandle, setDefault: Boolean = false, callId: String? = null) {
        val target = resolveCall(callId) ?: return
        runCatching { target.phoneAccountSelected(handle, setDefault) }
    }

    private fun resolveCall(callId: String?): Call? {
        if (callId != null) return callsById[callId]
        val primaryId = _snapshot.value.primaryCall?.id ?: return callsById.values.firstOrNull()
        return callsById[primaryId]
    }

    private fun buildConferenceParticipants(conferenceCall: Call): List<ConferenceParticipant> {
        val children = conferenceCall.children.orEmpty()
        return children.map { child ->
            val childId = idsByCall[child] ?: run {
                val generated = "call_${callIdCounter.getAndIncrement()}"
                idsByCall[child] = generated
                callsById[generated] = child
                generated
            }
            val rawNumber = child.details?.handle?.schemeSpecificPart.orEmpty()
            val lookup = rawNumber.takeIf { it.isNotBlank() }?.let { num ->
                runCatching { contactInfoResolver?.invoke(num) }.getOrNull()
            }
            val caps = child.details?.callCapabilities ?: 0
            ConferenceParticipant(
                id = childId,
                number = rawNumber,
                displayName = lookup?.displayName ?: child.details?.callerDisplayName?.takeIf { it.isNotBlank() },
                photoUri = lookup?.photoUri,
                canSeparate = (caps and Call.Details.CAPABILITY_SEPARATE_FROM_CONFERENCE) != 0,
                canDisconnect = (caps and Call.Details.CAPABILITY_DISCONNECT_FROM_CONFERENCE) != 0 ||
                    (caps and Call.Details.CAPABILITY_HOLD) != 0,
            )
        }
    }

    private fun publishSnapshot(
        lastDisconnectMessage: String? = null,
        newEndedSummary: EndedCallSummary? = null,
        clearEndedSummary: Boolean = false,
    ) {
        // Filter out conference child calls from top-level list so they appear inside their parent conference
        val topLevelEntries = callsById.entries.filter { (_, call) -> call.parent == null }

        val models = topLevelEntries.map { (id, call) ->
            val rawNumber = call.details?.handle?.schemeSpecificPart.orEmpty()
            val lookup = rawNumber.takeIf { it.isNotBlank() }?.let { num ->
                runCatching { contactInfoResolver?.invoke(num) }.getOrNull()
            }
            val accountLabel = runCatching {
                accountLabelResolver?.invoke(call.details?.accountHandle)
            }.getOrNull()
            val participants = buildConferenceParticipants(call)
            val rawState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                call.details.state
            } else {
                @Suppress("DEPRECATION")
                call.state
            }
            val mappedStatus = CallStateMapper.mapTelecomState(rawState)
            val detailsConnectTime = call.details?.connectTimeMillis ?: 0L
            if (detailsConnectTime > 0L) {
                activeStartTimeByCallId[id] = detailsConnectTime
            } else if (CallStateMapper.isOngoingLiveCall(mappedStatus)) {
                activeStartTimeByCallId.putIfAbsent(id, System.currentTimeMillis())
            }
            val fallbackConnectTime = activeStartTimeByCallId[id] ?: 0L

            CallStateMapper.fromTelecomCall(
                call = call,
                callId = id,
                resolvedContactName = lookup?.displayName,
                resolvedPhotoUri = lookup?.photoUri,
                accountLabel = accountLabel,
                conferenceParticipants = participants,
                fallbackConnectTimeMillis = fallbackConnectTime,
            )
        }.sortedBy { model ->
            when (model.status) {
                CallStatus.ACTIVE -> 0
                CallStatus.RINGING -> 1
                CallStatus.DIALING, CallStatus.CONNECTING, CallStatus.SELECT_PHONE_ACCOUNT -> 2
                CallStatus.HOLDING -> 3
                else -> 4
            }
        }

        val liveModels = models.filter { it.status != CallStatus.DISCONNECTED }
        val ringing = liveModels.firstOrNull { CallStateMapper.isIncomingState(it.status) }
        val ongoing = liveModels.filter { CallStateMapper.isOngoingLiveCall(it.status) }
        val waiting = if (ringing != null && ongoing.isNotEmpty()) ringing else null

        val primary = when {
            waiting != null -> ongoing.first()
            ringing != null -> ringing
            else -> models.firstOrNull()
        }
        val secondary = models.firstOrNull { it.id != primary?.id && it.id != waiting?.id }

        val disconnectedFallbackSummary = if (liveModels.isEmpty() && newEndedSummary == null && !clearEndedSummary) {
            models.firstOrNull { it.status == CallStatus.DISCONNECTED }?.let { endedModel ->
                val durationSeconds = if (endedModel.connectTimeMillis > 0L) {
                    ((System.currentTimeMillis() - endedModel.connectTimeMillis) / 1000L).coerceAtLeast(0L)
                } else {
                    0L
                }
                EndedCallSummary(
                    callerDisplayName = endedModel.callerDisplayName,
                    number = endedModel.number,
                    photoUri = endedModel.photoUri,
                    durationSeconds = durationSeconds,
                    accountLabel = endedModel.accountLabel,
                    disconnectReason = lastDisconnectMessage ?: endedModel.disconnectReason,
                    presentationRestricted = endedModel.presentationRestricted,
                )
            }
        } else {
            null
        }

        val resolvedEnded = when {
            clearEndedSummary -> null
            newEndedSummary != null -> newEndedSummary
            liveModels.isNotEmpty() -> null
            disconnectedFallbackSummary != null -> disconnectedFallbackSummary
            else -> _snapshot.value.endedCallSummary
        }

        val updated = _snapshot.value.copy(
            serviceBound = boundService != null,
            primaryCall = primary,
            secondaryCall = secondary,
            waitingCall = waiting,
            allCalls = models,
            endedCallSummary = resolvedEnded,
            lastDisconnectMessage = lastDisconnectMessage ?: _snapshot.value.lastDisconnectMessage,
        )
        _snapshot.value = updated
        onSnapshotUpdatedListener?.invoke(updated)
    }
}
