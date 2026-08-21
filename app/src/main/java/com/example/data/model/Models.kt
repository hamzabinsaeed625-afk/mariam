package com.example.data.model

enum class MessageType {
    TEXT,
    IMAGE,
    VOICE,
    CALL_INFO
}

enum class MessageStatus {
    SENDING,
    SENT,
    DELIVERED,
    READ,
    FAILED
}

enum class CallType {
    VOICE,
    VIDEO
}

enum class CallDirection {
    INCOMING,
    OUTGOING
}

enum class CallStatus {
    CONNECTING,
    RINGING,
    CONNECTED,
    COMPLETED,
    MISSED,
    REJECTED,
    CANCELLED
}

data class User(
    val id: String,
    val username: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val isOnline: Boolean = false,
    val lastSeen: Long = System.currentTimeMillis(),
    val bio: String = "🔒 PrivateChat User",
    val isBlocked: Boolean = false
)

data class Conversation(
    val id: String,
    val participantId: String,
    val participantUsername: String,
    val participantDisplayName: String,
    val participantAvatar: String? = null,
    val lastMessageText: String = "",
    val lastMessageTime: Long = System.currentTimeMillis(),
    val unreadCount: Int = 0,
    val isOnline: Boolean = false,
    val isTyping: Boolean = false
)

data class Message(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val recipientId: String,
    val ciphertext: String,
    val iv: String,
    val decryptedText: String,
    val messageType: MessageType = MessageType.TEXT,
    val attachmentUrl: String? = null,
    val attachmentDurationSec: Int = 0,
    val status: MessageStatus = MessageStatus.SENT,
    val timestamp: Long = System.currentTimeMillis(),
    val isOutgoing: Boolean = true
)

data class CallRecord(
    val id: String,
    val callerId: String,
    val calleeId: String,
    val peerUsername: String,
    val peerDisplayName: String,
    val peerAvatar: String? = null,
    val callType: CallType = CallType.VOICE,
    val direction: CallDirection = CallDirection.OUTGOING,
    val status: CallStatus = CallStatus.COMPLETED,
    val durationSeconds: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

data class BlockedUser(
    val blockedUserId: String,
    val username: String,
    val displayName: String,
    val blockedAt: Long = System.currentTimeMillis()
)

enum class CallSignalingType {
    OFFER,
    ANSWER,
    ICE_CANDIDATE,
    CALL_END,
    CALL_REJECT,
    RINGING
}

data class CallSignalingMessage(
    val id: String,
    val callSessionId: String,
    val senderId: String,
    val recipientId: String,
    val type: CallSignalingType,
    val sdpOrCandidateJson: String,
    val timestamp: Long = System.currentTimeMillis()
)
