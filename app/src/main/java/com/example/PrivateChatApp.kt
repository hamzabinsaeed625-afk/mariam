package com.example

import android.app.Application
import com.example.crypto.CryptoManager
import com.example.data.local.AppDatabase
import com.example.data.remote.GeminiService
import com.example.data.remote.SupabaseService
import com.example.data.repository.ChatRepository
import com.example.data.repository.GeminiRepository
import com.example.media.VoiceManager
import com.example.notification.NotificationHelper
import com.example.webrtc.CallManager

class PrivateChatApp : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var cryptoManager: CryptoManager
        private set
    lateinit var supabaseService: SupabaseService
        private set
    lateinit var repository: ChatRepository
        private set
    lateinit var voiceManager: VoiceManager
        private set
    lateinit var callManager: CallManager
        private set
    lateinit var notificationHelper: NotificationHelper
        private set
    lateinit var geminiService: GeminiService
        private set
    lateinit var geminiRepository: GeminiRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(this)
        cryptoManager = CryptoManager(this)
        supabaseService = SupabaseService(this)
        repository = ChatRepository(this, database, cryptoManager, supabaseService)
        voiceManager = VoiceManager(this)
        callManager = CallManager(this, repository, supabaseService)
        notificationHelper = NotificationHelper(this)
        geminiService = GeminiService(this)
        geminiRepository = GeminiRepository(database, geminiService)
    }
}

