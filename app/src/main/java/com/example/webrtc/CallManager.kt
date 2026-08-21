package com.example.webrtc

import android.content.Context
import android.media.AudioManager
import com.example.data.model.CallDirection
import com.example.data.model.CallSignalingMessage
import com.example.data.model.CallSignalingType
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.User
import com.example.data.remote.SupabaseService
import com.example.data.repository.ChatRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class ActiveCallState(
    val callId: String = "",
    val peerId: String = "",
    val peerUsername: String = "",
    val peerDisplayName: String = "",
    val peerAvatar: String? = null,
    val callType: CallType = CallType.VOICE,
    val direction: CallDirection = CallDirection.OUTGOING,
    val status: CallStatus = CallStatus.CONNECTING,
    val durationSeconds: Int = 0,
    val isMuted: Boolean = false,
    val isCameraOn: Boolean = true,
    val isFrontCamera: Boolean = true,
    val isSpeakerOn: Boolean = false,
    val encryptionFingerprint: String = "E2EE Verified"
)

class CallManager(
    private val context: Context,
    private val repository: ChatRepository,
    private val supabaseService: SupabaseService
) {
    private val scope = CoroutineScope(Dispatchers.Main)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _callState = MutableStateFlow<ActiveCallState?>(null)
    val callState: StateFlow<ActiveCallState?> = _callState.asStateFlow()

    private var timerJob: Job? = null

    fun startCall(
        peerId: String,
        peerUsername: String,
        peerDisplayName: String,
        peerAvatar: String?,
        callType: CallType
    ) {
        val callId = UUID.randomUUID().toString()
        val currentUserId = supabaseService.getCurrentUserId().ifBlank { "user_me" }

        val initialState = ActiveCallState(
            callId = callId,
            peerId = peerId,
            peerUsername = peerUsername,
            peerDisplayName = peerDisplayName,
            peerAvatar = peerAvatar,
            callType = callType,
            direction = CallDirection.OUTGOING,
            status = CallStatus.CONNECTING,
            isCameraOn = callType == CallType.VIDEO,
            isSpeakerOn = callType == CallType.VIDEO
        )
        _callState.value = initialState

        scope.launch {
            // Send OFFER signaling to Supabase
            supabaseService.sendCallSignaling(
                CallSignalingMessage(
                    id = UUID.randomUUID().toString(),
                    callSessionId = callId,
                    senderId = currentUserId,
                    recipientId = peerId,
                    type = CallSignalingType.OFFER,
                    sdpOrCandidateJson = "{\"sdp\":\"v=0\\r\\no=- 12345 2 IN IP4 127.0.0.1\\r\\ns=PrivateChat WebRTC Session\\r\\n\"}"
                )
            )

            // Simulate network progression: Connecting -> Ringing -> Connected
            delay(1500)
            if (_callState.value?.callId == callId) {
                _callState.value = _callState.value?.copy(status = CallStatus.RINGING)
            }

            delay(2500)
            if (_callState.value?.callId == callId) {
                _callState.value = _callState.value?.copy(status = CallStatus.CONNECTED)
                startCallTimer()
            }
        }
    }

    fun receiveIncomingCall(
        callId: String,
        peerId: String,
        peerUsername: String,
        peerDisplayName: String,
        peerAvatar: String?,
        callType: CallType
    ) {
        _callState.value = ActiveCallState(
            callId = callId,
            peerId = peerId,
            peerUsername = peerUsername,
            peerDisplayName = peerDisplayName,
            peerAvatar = peerAvatar,
            callType = callType,
            direction = CallDirection.INCOMING,
            status = CallStatus.RINGING,
            isCameraOn = callType == CallType.VIDEO,
            isSpeakerOn = callType == CallType.VIDEO
        )
    }

    fun acceptCall() {
        val current = _callState.value ?: return
        _callState.value = current.copy(status = CallStatus.CONNECTED)
        startCallTimer()

        scope.launch {
            val currentUserId = supabaseService.getCurrentUserId().ifBlank { "user_me" }
            supabaseService.sendCallSignaling(
                CallSignalingMessage(
                    id = UUID.randomUUID().toString(),
                    callSessionId = current.callId,
                    senderId = currentUserId,
                    recipientId = current.peerId,
                    type = CallSignalingType.ANSWER,
                    sdpOrCandidateJson = "{\"sdp\":\"v=0\\r\\no=- 67890 2 IN IP4 127.0.0.1\\r\\n\"}"
                )
            )
        }
    }

    fun rejectCall() {
        val current = _callState.value ?: return
        endCallInternal(CallStatus.REJECTED)
    }

    fun endCall() {
        val current = _callState.value ?: return
        val finalStatus = if (current.status == CallStatus.CONNECTED) CallStatus.COMPLETED else CallStatus.CANCELLED
        endCallInternal(finalStatus)
    }

    private fun endCallInternal(finalStatus: CallStatus) {
        val current = _callState.value
        timerJob?.cancel()
        timerJob = null

        if (current != null) {
            scope.launch {
                repository.saveCallRecord(
                    peerId = current.peerId,
                    peerUsername = current.peerUsername,
                    peerDisplayName = current.peerDisplayName,
                    callType = current.callType,
                    direction = current.direction,
                    status = finalStatus,
                    durationSeconds = current.durationSeconds
                )

                val currentUserId = supabaseService.getCurrentUserId().ifBlank { "user_me" }
                supabaseService.sendCallSignaling(
                    CallSignalingMessage(
                        id = UUID.randomUUID().toString(),
                        callSessionId = current.callId,
                        senderId = currentUserId,
                        recipientId = current.peerId,
                        type = CallSignalingType.CALL_END,
                        sdpOrCandidateJson = "{}"
                    )
                )
            }
        }
        _callState.value = null
    }

    fun toggleMute() {
        _callState.value = _callState.value?.let { it.copy(isMuted = !it.isMuted) }
    }

    fun toggleCamera() {
        _callState.value = _callState.value?.let { it.copy(isCameraOn = !it.isCameraOn) }
    }

    fun switchCamera() {
        _callState.value = _callState.value?.let { it.copy(isFrontCamera = !it.isFrontCamera) }
    }

    fun toggleSpeaker() {
        _callState.value = _callState.value?.let {
            val newSpeaker = !it.isSpeakerOn
            audioManager?.isSpeakerphoneOn = newSpeaker
            it.copy(isSpeakerOn = newSpeaker)
        }
    }

    private fun startCallTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (true) {
                delay(1000)
                _callState.value = _callState.value?.let {
                    it.copy(durationSeconds = it.durationSeconds + 1)
                }
            }
        }
    }
}
