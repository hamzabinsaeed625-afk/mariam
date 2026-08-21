package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.GeminiMessageEntity
import com.example.data.model.GeminiMessage
import com.example.data.model.GeminiModel
import com.example.data.model.GeminiPersona
import com.example.data.model.GroundedPlace
import com.example.data.remote.GeminiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class GeminiRepository(
    private val database: AppDatabase,
    val geminiService: GeminiService
) {
    private val dao = database.geminiMessageDao()

    fun getMessagesFlow(): Flow<List<GeminiMessage>> {
        return dao.getAllGeminiMessages().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun sendMessage(
        userPrompt: String,
        currentHistory: List<GeminiMessage>,
        model: GeminiModel,
        persona: GeminiPersona,
        customSystemInstruction: String? = null,
        enableMapsGrounding: Boolean = persona.enableMapsGrounding
    ): GeminiMessage {
        val userMsgId = UUID.randomUUID().toString()
        val userEntity = GeminiMessageEntity(
            id = userMsgId,
            role = "user",
            text = userPrompt.trim(),
            modelUsed = model.modelId,
            personaId = persona.id,
            isGroundedWithMaps = false,
            timestamp = System.currentTimeMillis()
        )
        dao.insertMessage(userEntity)

        // Convert current history into turns for Gemini API
        val turns = currentHistory.takeLast(16).map {
            GeminiService.GeminiChatTurn(
                role = it.role,
                text = it.text
            )
        }

        // Call Gemini Service
        val result = geminiService.generateChatResponse(
            history = turns,
            userPrompt = userPrompt.trim(),
            model = model,
            persona = persona,
            customSystemInstruction = customSystemInstruction,
            enableMapsGrounding = enableMapsGrounding
        )

        // Persist Model response
        val placesJson = if (result.placesFound.isNotEmpty()) {
            val arr = JSONArray()
            for (p in result.placesFound) {
                val obj = JSONObject()
                obj.put("title", p.title)
                obj.put("address", p.address)
                obj.put("rating", p.rating)
                obj.put("uri", p.uri)
                arr.put(obj)
            }
            arr.toString()
        } else null

        val modelMsgId = UUID.randomUUID().toString()
        val modelEntity = GeminiMessageEntity(
            id = modelMsgId,
            role = "model",
            text = result.text,
            modelUsed = result.modelUsed,
            personaId = persona.id,
            isGroundedWithMaps = result.isGroundedWithMaps,
            placesJson = placesJson,
            timestamp = System.currentTimeMillis()
        )
        dao.insertMessage(modelEntity)

        return modelEntity.toDomain()
    }

    suspend fun clearHistory() {
        dao.clearHistory()
    }

    suspend fun deleteMessage(id: String) {
        dao.deleteMessage(id)
    }

    private fun GeminiMessageEntity.toDomain(): GeminiMessage {
        val places = mutableListOf<GroundedPlace>()
        if (!placesJson.isNullOrBlank()) {
            try {
                val arr = JSONArray(placesJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    places.add(
                        GroundedPlace(
                            title = obj.optString("title", ""),
                            address = obj.optString("address").takeIf { it.isNotBlank() },
                            rating = obj.optString("rating").takeIf { it.isNotBlank() },
                            uri = obj.optString("uri").takeIf { it.isNotBlank() }
                        )
                    )
                }
            } catch (e: Exception) {
                // Ignore parse errors
            }
        }
        return GeminiMessage(
            id = id,
            role = role,
            text = text,
            modelUsed = modelUsed,
            personaId = personaId,
            isGroundedWithMaps = isGroundedWithMaps,
            placesFound = places,
            timestamp = timestamp
        )
    }
}
