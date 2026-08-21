package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.CallDirection
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.MessageStatus
import com.example.data.model.MessageType

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val recipientId: String,
    val ciphertext: String,
    val iv: String,
    val decryptedText: String,
    val messageType: String = MessageType.TEXT.name,
    val attachmentUrl: String? = null,
    val attachmentDurationSec: Int = 0,
    val status: String = MessageStatus.SENT.name,
    val timestamp: Long = System.currentTimeMillis(),
    val isOutgoing: Boolean = true
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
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

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val isOnline: Boolean = false,
    val lastSeen: Long = System.currentTimeMillis(),
    val bio: String = "🔒 PrivateChat User",
    val isBlocked: Boolean = false
)

@Entity(tableName = "calls")
data class CallRecordEntity(
    @PrimaryKey val id: String,
    val callerId: String,
    val calleeId: String,
    val peerUsername: String,
    val peerDisplayName: String,
    val peerAvatar: String? = null,
    val callType: String = CallType.VOICE.name,
    val direction: String = CallDirection.OUTGOING.name,
    val status: String = CallStatus.COMPLETED.name,
    val durationSeconds: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "blocked_users")
data class BlockedUserEntity(
    @PrimaryKey val blockedUserId: String,
    val username: String,
    val displayName: String,
    val blockedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "gemini_messages")
data class GeminiMessageEntity(
    @PrimaryKey val id: String,
    val role: String,
    val text: String,
    val modelUsed: String,
    val personaId: String,
    val isGroundedWithMaps: Boolean,
    val placesJson: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

