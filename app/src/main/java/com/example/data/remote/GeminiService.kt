package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.GeminiModel
import com.example.data.model.GeminiPersona
import com.example.data.model.GroundedPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiService(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val prefs = context.getSharedPreferences("gemini_prefs", Context.MODE_PRIVATE)

    fun getCustomApiKey(): String {
        return prefs.getString("custom_api_key", "") ?: ""
    }

    fun setCustomApiKey(key: String) {
        prefs.edit().putString("custom_api_key", key.trim()).apply()
    }

    fun getEffectiveApiKey(): String {
        val customKey = getCustomApiKey()
        if (customKey.isNotBlank()) return customKey

        return try {
            val key = BuildConfig.GEMINI_API_KEY
            if (key != "MY_GEMINI_API_KEY" && key.isNotBlank()) key else ""
        } catch (e: Throwable) {
            ""
        }
    }

    data class GeminiChatTurn(
        val role: String, // "user" or "model"
        val text: String
    )

    data class GeminiResponseResult(
        val text: String,
        val modelUsed: String,
        val isGroundedWithMaps: Boolean,
        val placesFound: List<GroundedPlace> = emptyList(),
        val error: String? = null
    )

    suspend fun generateChatResponse(
        history: List<GeminiChatTurn>,
        userPrompt: String,
        model: GeminiModel = GeminiModel.FLASH,
        persona: GeminiPersona = GeminiPersona.GENERAL,
        customSystemInstruction: String? = null,
        enableMapsGrounding: Boolean = persona.enableMapsGrounding
    ): GeminiResponseResult = withContext(Dispatchers.IO) {
        val apiKey = getEffectiveApiKey()

        if (apiKey.isBlank()) {
            return@withContext GeminiResponseResult(
                text = "⚠️ Gemini API Key not found. Please set your API key in AI Studio Secrets panel or enter it in Gemini Settings.",
                modelUsed = model.modelId,
                isGroundedWithMaps = false,
                error = "Missing API Key"
            )
        }

        try {
            val modelEndpoint = model.modelId
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelEndpoint:generateContent?key=$apiKey"

            val rootJson = JSONObject()

            // System Instruction
            val systemText = customSystemInstruction?.takeIf { it.isNotBlank() } ?: persona.systemInstruction
            val systemObj = JSONObject()
            val sysParts = JSONArray()
            val sysPart = JSONObject()
            sysPart.put("text", systemText)
            sysParts.put(sysPart)
            systemObj.put("parts", sysParts)
            rootJson.put("systemInstruction", systemObj)

            // Multi-turn Contents Array
            val contentsArray = JSONArray()

            // Add previous conversation history
            for (turn in history) {
                if (turn.text.isBlank()) continue
                val turnObj = JSONObject()
                turnObj.put("role", if (turn.role == "user") "user" else "model")
                val parts = JSONArray()
                val part = JSONObject()
                part.put("text", turn.text)
                parts.put(part)
                turnObj.put("parts", parts)
                contentsArray.put(turnObj)
            }

            // Add current user prompt
            val currentUserTurn = JSONObject()
            currentUserTurn.put("role", "user")
            val currentParts = JSONArray()
            val currentPart = JSONObject()
            currentPart.put("text", userPrompt)
            currentParts.put(currentPart)
            currentUserTurn.put("parts", currentParts)
            contentsArray.put(currentUserTurn)

            rootJson.put("contents", contentsArray)

            // Maps Grounding tools
            if (enableMapsGrounding) {
                val toolsArray = JSONArray()
                val mapsTool = JSONObject()
                mapsTool.put("googleMaps", JSONObject())
                toolsArray.put(mapsTool)
                rootJson.put("tools", toolsArray)
            }

            // Generation Config
            val generationConfig = JSONObject()
            generationConfig.put("temperature", if (persona == GeminiPersona.CYBERSECURITY) 0.2 else 0.7)
            rootJson.put("generationConfig", generationConfig)

            val requestBody = rootJson.toString().toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .addHeader("Content-Type", "application/json")
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                Log.e("GeminiService", "API Error ${response.code}: $responseBody")
                val errorMsg = try {
                    val errorJson = JSONObject(responseBody)
                    errorJson.optJSONObject("error")?.optString("message") ?: "HTTP ${response.code}"
                } catch (e: Exception) {
                    "HTTP ${response.code}: $responseBody"
                }
                return@withContext GeminiResponseResult(
                    text = "❌ Gemini Error: $errorMsg",
                    modelUsed = model.modelId,
                    isGroundedWithMaps = false,
                    error = errorMsg
                )
            }

            val respJson = JSONObject(responseBody)
            val candidates = respJson.optJSONArray("candidates")
            if (candidates == null || candidates.length() == 0) {
                return@withContext GeminiResponseResult(
                    text = "No response generated by model.",
                    modelUsed = model.modelId,
                    isGroundedWithMaps = false
                )
            }

            val firstCandidate = candidates.getJSONObject(0)
            val content = firstCandidate.optJSONObject("content")
            val parts = content?.optJSONArray("parts")

            val responseTextBuilder = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val p = parts.getJSONObject(i)
                    val t = p.optString("text", "")
                    if (t.isNotEmpty()) {
                        responseTextBuilder.append(t)
                    }
                }
            }

            // Parse Grounding Metadata (Google Maps Grounding)
            val groundingMetadata = firstCandidate.optJSONObject("groundingMetadata")
            val places = mutableListOf<GroundedPlace>()
            var isGrounded = enableMapsGrounding

            if (groundingMetadata != null) {
                isGrounded = true
                val chunks = groundingMetadata.optJSONArray("groundingChunks")
                if (chunks != null) {
                    for (i in 0 until chunks.length()) {
                        val chunk = chunks.getJSONObject(i)
                        val mapsObj = chunk.optJSONObject("maps")
                        val webObj = chunk.optJSONObject("web")
                        if (mapsObj != null) {
                            val title = mapsObj.optString("title", mapsObj.optString("name", "Location"))
                            val address = mapsObj.optString("address", mapsObj.optString("formattedAddress", ""))
                            val uri = mapsObj.optString("uri", "")
                            places.add(GroundedPlace(title = title, address = address.ifBlank { null }, uri = uri.ifBlank { null }))
                        } else if (webObj != null) {
                            val title = webObj.optString("title", "")
                            val uri = webObj.optString("uri", "")
                            if (title.isNotBlank()) {
                                places.add(GroundedPlace(title = title, uri = uri.ifBlank { null }))
                            }
                        }
                    }
                }
            }

            val finalText = responseTextBuilder.toString().ifBlank { "Received response from $model" }

            GeminiResponseResult(
                text = finalText,
                modelUsed = model.modelId,
                isGroundedWithMaps = isGrounded,
                placesFound = places
            )
        } catch (e: Exception) {
            Log.e("GeminiService", "Exception calling Gemini", e)
            GeminiResponseResult(
                text = "Network or parsing error: ${e.localizedMessage ?: e.message}",
                modelUsed = model.modelId,
                isGroundedWithMaps = false,
                error = e.message
            )
        }
    }
}
