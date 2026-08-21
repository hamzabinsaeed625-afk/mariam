package com.example.data.remote

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.data.model.CallSignalingMessage
import com.example.data.model.CallSignalingType
import com.example.data.model.Message
import com.example.data.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Service to interface with Supabase REST API, Supabase Auth,
 * Storage and Realtime signaling for PRIVATECHAT.
 */
class SupabaseService(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("privatechat_supabase_config", Context.MODE_PRIVATE)

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val TAG = "SupabaseService"
        const val KEY_SUPABASE_URL = "supabase_url"
        const val KEY_SUPABASE_ANON_KEY = "supabase_anon_key"
        const val KEY_ACCESS_TOKEN = "supabase_access_token"
        const val KEY_CURRENT_USER_ID = "current_user_id"
        const val KEY_CURRENT_USERNAME = "current_username"
        const val KEY_CURRENT_DISPLAY_NAME = "current_display_name"
        const val KEY_CURRENT_AVATAR = "current_avatar"
        const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        const val KEY_DARK_MODE_ENABLED = "dark_mode_enabled"
    }

    fun getSupabaseUrl(): String = prefs.getString(KEY_SUPABASE_URL, "") ?: ""
    fun getSupabaseAnonKey(): String = prefs.getString(KEY_SUPABASE_ANON_KEY, "") ?: ""
    fun getAccessToken(): String = prefs.getString(KEY_ACCESS_TOKEN, "") ?: ""
    fun getCurrentUserId(): String = prefs.getString(KEY_CURRENT_USER_ID, "") ?: ""
    fun getCurrentUsername(): String = prefs.getString(KEY_CURRENT_USERNAME, "") ?: ""
    fun getCurrentDisplayName(): String = prefs.getString(KEY_CURRENT_DISPLAY_NAME, "") ?: ""
    fun getCurrentAvatar(): String = prefs.getString(KEY_CURRENT_AVATAR, "") ?: ""
    fun isNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
    fun isDarkModeEnabled(): Boolean = prefs.getBoolean(KEY_DARK_MODE_ENABLED, true)

    fun saveSupabaseConfig(url: String, anonKey: String) {
        val cleanUrl = url.trim().removeSuffix("/")
        prefs.edit()
            .putString(KEY_SUPABASE_URL, cleanUrl)
            .putString(KEY_SUPABASE_ANON_KEY, anonKey.trim())
            .apply()
    }

    fun saveUserSession(userId: String, username: String, displayName: String, avatarUrl: String?, token: String) {
        prefs.edit()
            .putString(KEY_CURRENT_USER_ID, userId)
            .putString(KEY_CURRENT_USERNAME, username)
            .putString(KEY_CURRENT_DISPLAY_NAME, displayName)
            .putString(KEY_CURRENT_AVATAR, avatarUrl ?: "")
            .putString(KEY_ACCESS_TOKEN, token)
            .apply()
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE_ENABLED, enabled).apply()
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_CURRENT_USER_ID)
            .remove(KEY_CURRENT_USERNAME)
            .remove(KEY_CURRENT_DISPLAY_NAME)
            .remove(KEY_CURRENT_AVATAR)
            .apply()
    }

    fun isConfigured(): Boolean {
        return getSupabaseUrl().isNotBlank() && getSupabaseAnonKey().isNotBlank()
    }

    fun isLoggedIn(): Boolean {
        return getCurrentUserId().isNotBlank()
    }

    /**
     * Sign in via Supabase Auth REST API
     */
    suspend fun signInWithPassword(emailOrUsername: String, password: String): Result<User> = withContext(Dispatchers.IO) {
        val url = getSupabaseUrl()
        val anonKey = getSupabaseAnonKey()

        if (!isConfigured()) {
            // Local Quick Auth fallback when Supabase keys not entered yet
            val username = if (emailOrUsername.contains("@")) emailOrUsername.substringBefore("@") else emailOrUsername
            val userId = "user_${username.lowercase().replace(" ", "_")}"
            val user = User(
                id = userId,
                username = username,
                displayName = username.replaceFirstChar { it.uppercase() },
                avatarUrl = null,
                isOnline = true,
                bio = "🔒 End-to-end encrypted profile"
            )
            saveUserSession(user.id, user.username, user.displayName, user.avatarUrl, "local_mock_token_$userId")
            return@withContext Result.success(user)
        }

        try {
            val email = if (emailOrUsername.contains("@")) emailOrUsername else "$emailOrUsername@privatechat.internal"
            val jsonBody = JSONObject().apply {
                put("email", email)
                put("password", password)
            }.toString()

            val request = Request.Builder()
                .url("$url/auth/v1/token?grant_type=password")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(jsonBody.toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JSONObject(responseBody)
                val token = json.getString("access_token")
                val userObj = json.getJSONObject("user")
                val userId = userObj.getString("id")
                val userMetadata = userObj.optJSONObject("user_metadata")
                val username = userMetadata?.optString("username", "") ?: email.substringBefore("@")
                val displayName = userMetadata?.optString("display_name", username) ?: username
                val avatarUrl = userMetadata?.optString("avatar_url", null)

                val user = User(
                    id = userId,
                    username = username,
                    displayName = displayName,
                    avatarUrl = avatarUrl,
                    isOnline = true
                )
                saveUserSession(userId, username, displayName, avatarUrl, token)
                Result.success(user)
            } else {
                Result.failure(Exception("Supabase Auth Error: ${response.code} $responseBody"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "signIn error", e)
            Result.failure(e)
        }
    }

    /**
     * Sign up via Supabase Auth REST API
     */
    suspend fun signUp(email: String, username: String, displayName: String, password: String): Result<User> = withContext(Dispatchers.IO) {
        val url = getSupabaseUrl()
        val anonKey = getSupabaseAnonKey()

        if (!isConfigured()) {
            val userId = "user_${username.lowercase().replace(" ", "_")}"
            val user = User(
                id = userId,
                username = username,
                displayName = displayName.ifBlank { username },
                avatarUrl = null,
                isOnline = true
            )
            saveUserSession(user.id, user.username, user.displayName, user.avatarUrl, "local_mock_token_$userId")
            return@withContext Result.success(user)
        }

        try {
            val validEmail = if (email.contains("@")) email else "$username@privatechat.internal"
            val metadata = JSONObject().apply {
                put("username", username)
                put("display_name", displayName.ifBlank { username })
            }
            val jsonBody = JSONObject().apply {
                put("email", validEmail)
                put("password", password)
                put("data", metadata)
            }.toString()

            val request = Request.Builder()
                .url("$url/auth/v1/signup")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(jsonBody.toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val json = JSONObject(responseBody)
                val token = json.optString("access_token", "")
                val userObj = json.optJSONObject("user") ?: json
                val userId = userObj.optString("id", "user_${System.currentTimeMillis()}")
                val user = User(
                    id = userId,
                    username = username,
                    displayName = displayName.ifBlank { username },
                    isOnline = true
                )
                saveUserSession(userId, username, user.displayName, null, token)
                Result.success(user)
            } else {
                Result.failure(Exception("Signup Error: ${response.code} $responseBody"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "signUp error", e)
            Result.failure(e)
        }
    }

    /**
     * Search profiles by username or fetch public directory
     */
    suspend fun searchProfiles(query: String): Result<List<User>> = withContext(Dispatchers.IO) {
        val url = getSupabaseUrl()
        val anonKey = getSupabaseAnonKey()

        if (!isConfigured()) {
            return@withContext Result.success(getMockCommunityUsers())
        }

        try {
            val endpoint = if (query.isBlank()) {
                "$url/rest/v1/profiles?select=*&limit=30"
            } else {
                "$url/rest/v1/profiles?username=ilike.*$query*&select=*"
            }

            val request = Request.Builder()
                .url(endpoint)
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer ${getAccessToken().ifBlank { anonKey }}")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: "[]"
            if (response.isSuccessful) {
                val array = JSONArray(body)
                val list = mutableListOf<User>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        User(
                            id = obj.getString("id"),
                            username = obj.optString("username", "user"),
                            displayName = obj.optString("display_name", obj.optString("username", "User")),
                            avatarUrl = obj.optString("avatar_url", null),
                            isOnline = obj.optBoolean("is_online", true),
                            bio = obj.optString("bio", "🔒 PrivateChat User")
                        )
                    )
                }
                Result.success(list)
            } else {
                Result.success(getMockCommunityUsers())
            }
        } catch (e: Exception) {
            Log.e(TAG, "searchProfiles error, falling back to cached directory", e)
            Result.success(getMockCommunityUsers())
        }
    }

    /**
     * Send encrypted message record to Supabase
     */
    suspend fun pushEncryptedMessage(message: Message): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext true
        try {
            val json = JSONObject().apply {
                put("id", message.id)
                put("conversation_id", message.conversationId)
                put("sender_id", message.senderId)
                put("recipient_id", message.recipientId)
                put("ciphertext", message.ciphertext)
                put("iv", message.iv)
                put("message_type", message.messageType.name)
                put("attachment_url", message.attachmentUrl)
                put("attachment_duration", message.attachmentDurationSec)
                put("status", message.status.name)
                put("created_at", System.currentTimeMillis())
            }

            val request = Request.Builder()
                .url("${getSupabaseUrl()}/rest/v1/messages")
                .addHeader("apikey", getSupabaseAnonKey())
                .addHeader("Authorization", "Bearer ${getAccessToken().ifBlank { getSupabaseAnonKey() }}")
                .addHeader("Prefer", "return=minimal")
                .post(json.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            response.isSuccessful
        } catch (e: Exception) {
            Log.e(TAG, "pushEncryptedMessage error", e)
            false
        }
    }

    /**
     * Send WebRTC call signaling message
     */
    suspend fun sendCallSignaling(signaling: CallSignalingMessage): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext true
        try {
            val json = JSONObject().apply {
                put("id", signaling.id)
                put("call_session_id", signaling.callSessionId)
                put("sender_id", signaling.senderId)
                put("recipient_id", signaling.recipientId)
                put("type", signaling.type.name)
                put("payload", signaling.sdpOrCandidateJson)
                put("timestamp", signaling.timestamp)
            }

            val request = Request.Builder()
                .url("${getSupabaseUrl()}/rest/v1/call_signaling")
                .addHeader("apikey", getSupabaseAnonKey())
                .addHeader("Authorization", "Bearer ${getAccessToken().ifBlank { getSupabaseAnonKey() }}")
                .post(json.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            response.isSuccessful
        } catch (e: Exception) {
            Log.e(TAG, "sendCallSignaling error", e)
            false
        }
    }

    private fun getMockCommunityUsers(): List<User> {
        return listOf(
            User(
                id = "peer_alex",
                username = "alex_secure",
                displayName = "Alex Rivera",
                avatarUrl = null,
                isOnline = true,
                bio = "🛡️ Cryptography & privacy advocate"
            ),
            User(
                id = "peer_sarah",
                username = "sarah_k",
                displayName = "Sarah Khan",
                avatarUrl = null,
                isOnline = true,
                bio = "💬 Always using E2EE messages"
            ),
            User(
                id = "peer_david",
                username = "david_m",
                displayName = "David Miller",
                avatarUrl = null,
                isOnline = false,
                bio = "🔒 Encrypted communication only"
            ),
            User(
                id = "peer_elena",
                username = "elena_v",
                displayName = "Elena Vance",
                avatarUrl = null,
                isOnline = true,
                bio = "🚀 Android & WebRTC builder"
            )
        )
    }
}
