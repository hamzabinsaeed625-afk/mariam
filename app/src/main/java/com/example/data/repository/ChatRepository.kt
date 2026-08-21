package com.example.data.repository

import android.content.Context
import com.example.crypto.CryptoManager
import com.example.data.local.AppDatabase
import com.example.data.local.BlockedUserEntity
import com.example.data.local.CallRecordEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.UserEntity
import com.example.data.model.BlockedUser
import com.example.data.model.CallDirection
import com.example.data.model.CallRecord
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.Conversation
import com.example.data.model.Message
import com.example.data.model.MessageStatus
import com.example.data.model.MessageType
import com.example.data.model.User
import com.example.data.remote.SupabaseService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID

class ChatRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val cryptoManager: CryptoManager,
    val supabaseService: SupabaseService
) {
    private val scope = CoroutineScope(Dispatchers.IO)

    init {
        scope.launch {
            seedInitialDataIfEmpty()
        }
    }

    private suspend fun seedInitialDataIfEmpty() {
        val currentUserId = supabaseService.getCurrentUserId().ifBlank { "user_me" }
        val sampleUsers = listOf(
            UserEntity(
                id = "peer_alex",
                username = "alex_secure",
                displayName = "Alex Rivera",
                avatarUrl = null,
                isOnline = true,
                bio = "🛡️ Cryptography & privacy advocate"
            ),
            UserEntity(
                id = "peer_sarah",
                username = "sarah_k",
                displayName = "Sarah Khan",
                avatarUrl = null,
                isOnline = true,
                bio = "💬 Always using E2EE messages"
            ),
            UserEntity(
                id = "peer_david",
                username = "david_m",
                displayName = "David Miller",
                avatarUrl = null,
                isOnline = false,
                bio = "🔒 Encrypted communication only"
            )
        )
        database.userDao().insertUsers(sampleUsers)

        // Seed conversations if none exist
        val conv1Id = "conv_alex"
        val existingConv = database.conversationDao().getConversationById(conv1Id)
        if (existingConv == null) {
            val conv1 = ConversationEntity(
                id = conv1Id,
                participantId = "peer_alex",
                participantUsername = "alex_secure",
                participantDisplayName = "Alex Rivera",
                participantAvatar = null,
                lastMessageText = "Verified AES-256 keys. All communications are private.",
                lastMessageTime = System.currentTimeMillis() - 1000 * 60 * 15,
                unreadCount = 1,
                isOnline = true
            )
            database.conversationDao().insertConversation(conv1)

            val secretKey = cryptoManager.deriveConversationKey(currentUserId, "peer_alex")
            val (c1, iv1) = cryptoManager.encrypt("Hey! Glad you're on PRIVATECHAT.", secretKey)
            val (c2, iv2) = cryptoManager.encrypt("Verified AES-256 keys. All communications are private.", secretKey)

            database.messageDao().insertMessages(
                listOf(
                    MessageEntity(
                        id = UUID.randomUUID().toString(),
                        conversationId = conv1Id,
                        senderId = currentUserId,
                        recipientId = "peer_alex",
                        ciphertext = c1,
                        iv = iv1,
                        decryptedText = "Hey! Glad you're on PRIVATECHAT.",
                        messageType = MessageType.TEXT.name,
                        status = MessageStatus.READ.name,
                        timestamp = System.currentTimeMillis() - 1000 * 60 * 20,
                        isOutgoing = true
                    ),
                    MessageEntity(
                        id = UUID.randomUUID().toString(),
                        conversationId = conv1Id,
                        senderId = "peer_alex",
                        recipientId = currentUserId,
                        ciphertext = c2,
                        iv = iv2,
                        decryptedText = "Verified AES-256 keys. All communications are private.",
                        messageType = MessageType.TEXT.name,
                        status = MessageStatus.READ.name,
                        timestamp = System.currentTimeMillis() - 1000 * 60 * 15,
                        isOutgoing = false
                    )
                )
            )

            // Seed sample call record
            database.callDao().insertCall(
                CallRecordEntity(
                    id = UUID.randomUUID().toString(),
                    callerId = "peer_alex",
                    calleeId = currentUserId,
                    peerUsername = "alex_secure",
                    peerDisplayName = "Alex Rivera",
                    callType = CallType.VOICE.name,
                    direction = CallDirection.INCOMING.name,
                    status = CallStatus.COMPLETED.name,
                    durationSeconds = 142,
                    timestamp = System.currentTimeMillis() - 1000 * 60 * 60 * 2
                )
            )
        }
    }

    fun getConversationsFlow(): Flow<List<Conversation>> {
        return database.conversationDao().getAllConversations().map { list ->
            list.map { entity ->
                Conversation(
                    id = entity.id,
                    participantId = entity.participantId,
                    participantUsername = entity.participantUsername,
                    participantDisplayName = entity.participantDisplayName,
                    participantAvatar = entity.participantAvatar,
                    lastMessageText = entity.lastMessageText,
                    lastMessageTime = entity.lastMessageTime,
                    unreadCount = entity.unreadCount,
                    isOnline = entity.isOnline,
                    isTyping = entity.isTyping
                )
            }
        }
    }

    fun getMessagesFlow(conversationId: String, currentUserId: String, peerId: String): Flow<List<Message>> {
        val secretKey = cryptoManager.deriveConversationKey(currentUserId, peerId)
        return database.messageDao().getMessagesForConversation(conversationId).map { list ->
            list.map { entity ->
                val decrypted = if (entity.decryptedText.isNotBlank()) {
                    entity.decryptedText
                } else {
                    cryptoManager.decrypt(entity.ciphertext, entity.iv, secretKey)
                }
                Message(
                    id = entity.id,
                    conversationId = entity.conversationId,
                    senderId = entity.senderId,
                    recipientId = entity.recipientId,
                    ciphertext = entity.ciphertext,
                    iv = entity.iv,
                    decryptedText = decrypted,
                    messageType = try { MessageType.valueOf(entity.messageType) } catch (e: Exception) { MessageType.TEXT },
                    attachmentUrl = entity.attachmentUrl,
                    attachmentDurationSec = entity.attachmentDurationSec,
                    status = try { MessageStatus.valueOf(entity.status) } catch (e: Exception) { MessageStatus.SENT },
                    timestamp = entity.timestamp,
                    isOutgoing = entity.isOutgoing
                )
            }
        }
    }

    suspend fun sendMessage(
        conversationId: String,
        recipientId: String,
        recipientUsername: String,
        recipientDisplayName: String,
        text: String,
        messageType: MessageType = MessageType.TEXT,
        attachmentUrl: String? = null,
        durationSec: Int = 0
    ) {
        val currentUserId = supabaseService.getCurrentUserId().ifBlank { "user_me" }
        val messageId = UUID.randomUUID().toString()
        val timestamp = System.currentTimeMillis()

        val secretKey = cryptoManager.deriveConversationKey(currentUserId, recipientId)
        val (ciphertext, iv) = cryptoManager.encrypt(text, secretKey)

        val messageEntity = MessageEntity(
            id = messageId,
            conversationId = conversationId,
            senderId = currentUserId,
            recipientId = recipientId,
            ciphertext = ciphertext,
            iv = iv,
            decryptedText = text,
            messageType = messageType.name,
            attachmentUrl = attachmentUrl,
            attachmentDurationSec = durationSec,
            status = MessageStatus.SENT.name,
            timestamp = timestamp,
            isOutgoing = true
        )

        database.messageDao().insertMessage(messageEntity)

        val previewText = when (messageType) {
            MessageType.TEXT -> text
            MessageType.IMAGE -> "📷 Photo"
            MessageType.VOICE -> "🎤 Voice message (${durationSec}s)"
            MessageType.CALL_INFO -> "📞 Call"
        }

        val conv = ConversationEntity(
            id = conversationId,
            participantId = recipientId,
            participantUsername = recipientUsername,
            participantDisplayName = recipientDisplayName,
            lastMessageText = previewText,
            lastMessageTime = timestamp,
            unreadCount = 0,
            isOnline = true
        )
        database.conversationDao().insertConversation(conv)

        // Push to Supabase if configured
        scope.launch {
            val messageModel = Message(
                id = messageId,
                conversationId = conversationId,
                senderId = currentUserId,
                recipientId = recipientId,
                ciphertext = ciphertext,
                iv = iv,
                decryptedText = text,
                messageType = messageType,
                attachmentUrl = attachmentUrl,
                attachmentDurationSec = durationSec,
                status = MessageStatus.SENT,
                timestamp = timestamp,
                isOutgoing = true
            )
            supabaseService.pushEncryptedMessage(messageModel)

            // Simulate delivery & read transition after short delay
            delay(1200)
            database.messageDao().updateMessageStatus(messageId, MessageStatus.DELIVERED.name)
            delay(1500)
            database.messageDao().updateMessageStatus(messageId, MessageStatus.READ.name)

            // Automated smart echo response if talking with demo peers
            if (recipientId.startsWith("peer_")) {
                delay(2000)
                simulateIncomingPeerResponse(conversationId, recipientId, recipientUsername, recipientDisplayName, text)
            }
        }
    }

    private suspend fun simulateIncomingPeerResponse(
        conversationId: String,
        peerId: String,
        peerUsername: String,
        peerDisplayName: String,
        originalText: String
    ) {
        val currentUserId = supabaseService.getCurrentUserId().ifBlank { "user_me" }
        val replyText = when {
            originalText.contains("call", ignoreCase = true) -> "Ready for an encrypted voice/video call anytime! 📞"
            originalText.contains("photo", ignoreCase = true) || originalText.contains("image", ignoreCase = true) -> "Received the encrypted photo securely! 🔒"
            originalText.contains("hello", ignoreCase = true) || originalText.contains("hi", ignoreCase = true) -> "Hello! Our connection is end-to-end encrypted with AES-256-GCM. 🛡️"
            else -> "Got your message: \"$originalText\". E2EE verified. 🔐"
        }

        val secretKey = cryptoManager.deriveConversationKey(currentUserId, peerId)
        val (c, iv) = cryptoManager.encrypt(replyText, secretKey)
        val incomingId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        database.messageDao().insertMessage(
            MessageEntity(
                id = incomingId,
                conversationId = conversationId,
                senderId = peerId,
                recipientId = currentUserId,
                ciphertext = c,
                iv = iv,
                decryptedText = replyText,
                messageType = MessageType.TEXT.name,
                status = MessageStatus.READ.name,
                timestamp = now,
                isOutgoing = false
            )
        )

        database.conversationDao().insertConversation(
            ConversationEntity(
                id = conversationId,
                participantId = peerId,
                participantUsername = peerUsername,
                participantDisplayName = peerDisplayName,
                lastMessageText = replyText,
                lastMessageTime = now,
                unreadCount = 0,
                isOnline = true
            )
        )
    }

    fun getCallsFlow(): Flow<List<CallRecord>> {
        return database.callDao().getAllCalls().map { list ->
            list.map { entity ->
                CallRecord(
                    id = entity.id,
                    callerId = entity.callerId,
                    calleeId = entity.calleeId,
                    peerUsername = entity.peerUsername,
                    peerDisplayName = entity.peerDisplayName,
                    peerAvatar = entity.peerAvatar,
                    callType = try { CallType.valueOf(entity.callType) } catch (e: Exception) { CallType.VOICE },
                    direction = try { CallDirection.valueOf(entity.direction) } catch (e: Exception) { CallDirection.OUTGOING },
                    status = try { CallStatus.valueOf(entity.status) } catch (e: Exception) { CallStatus.COMPLETED },
                    durationSeconds = entity.durationSeconds,
                    timestamp = entity.timestamp
                )
            }
        }
    }

    suspend fun saveCallRecord(
        peerId: String,
        peerUsername: String,
        peerDisplayName: String,
        callType: CallType,
        direction: CallDirection,
        status: CallStatus,
        durationSeconds: Int
    ) {
        val currentUserId = supabaseService.getCurrentUserId().ifBlank { "user_me" }
        val record = CallRecordEntity(
            id = UUID.randomUUID().toString(),
            callerId = if (direction == CallDirection.OUTGOING) currentUserId else peerId,
            calleeId = if (direction == CallDirection.OUTGOING) peerId else currentUserId,
            peerUsername = peerUsername,
            peerDisplayName = peerDisplayName,
            callType = callType.name,
            direction = direction.name,
            status = status.name,
            durationSeconds = durationSeconds,
            timestamp = System.currentTimeMillis()
        )
        database.callDao().insertCall(record)
    }

    fun getBlockedUsersFlow(): Flow<List<BlockedUser>> {
        return database.blockedUserDao().getAllBlockedUsers().map { list ->
            list.map { entity ->
                BlockedUser(
                    blockedUserId = entity.blockedUserId,
                    username = entity.username,
                    displayName = entity.displayName,
                    blockedAt = entity.blockedAt
                )
            }
        }
    }

    suspend fun blockUser(userId: String, username: String, displayName: String) {
        database.blockedUserDao().insertBlockedUser(
            BlockedUserEntity(
                blockedUserId = userId,
                username = username,
                displayName = displayName,
                blockedAt = System.currentTimeMillis()
            )
        )
        database.userDao().setBlockedStatus(userId, true)
    }

    suspend fun unblockUser(userId: String) {
        database.blockedUserDao().removeBlockedUser(userId)
        database.userDao().setBlockedStatus(userId, false)
    }

    suspend fun resetConversationUnread(conversationId: String) {
        database.conversationDao().resetUnreadCount(conversationId)
    }

    suspend fun deleteConversation(conversationId: String) {
        database.conversationDao().deleteConversation(conversationId)
        database.messageDao().clearConversationMessages(conversationId)
    }
}
