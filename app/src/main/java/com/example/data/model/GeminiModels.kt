package com.example.data.model

enum class GeminiModel(val modelId: String, val displayName: String, val description: String, val badge: String) {
    FLASH(
        modelId = "gemini-3.5-flash",
        displayName = "Gemini 3.5 Flash",
        description = "General tasks & Google Maps Grounding",
        badge = "General / Maps"
    ),
    PRO(
        modelId = "gemini-3.1-pro-preview",
        displayName = "Gemini 3.1 Pro",
        description = "Complex tasks & deep cryptographic reasoning",
        badge = "Complex Tasks"
    ),
    FLASH_LITE(
        modelId = "gemini-3.1-flash-lite-preview",
        displayName = "Gemini 3.1 Flash Lite",
        description = "Fast tasks & instant responses",
        badge = "Fast / Lite"
    )
}

enum class GeminiPersona(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconEmoji: String,
    val defaultModel: GeminiModel,
    val systemInstruction: String,
    val enableMapsGrounding: Boolean
) {
    MAPS_EXPLORER(
        id = "maps_explorer",
        title = "Maps & Local Guide",
        subtitle = "Google Maps Grounded places, hours & reviews",
        iconEmoji = "📍",
        defaultModel = GeminiModel.FLASH,
        systemInstruction = "You are a knowledgeable Local Guide and Travel Assistant inside PrivateChat. You use real-time Google Maps Grounding to find places, venues, cafes, attractions, addresses, business hours, and accurate geospatial recommendations. Always provide clear, well-structured place summaries with ratings, addresses, and helpful local tips.",
        enableMapsGrounding = true
    ),
    CYBERSECURITY(
        id = "cybersecurity",
        title = "Security & Crypto Auditor",
        subtitle = "Zero-knowledge encryption & privacy analysis",
        iconEmoji = "🛡️",
        defaultModel = GeminiModel.PRO,
        systemInstruction = "You are a senior Cybersecurity Engineer and Cryptography Specialist. You assist users with zero-knowledge architecture, AES-256-GCM symmetric encryption, PBKDF2 key derivation, WebRTC DTLS-SRTP signaling security, privacy threat modeling, and best practices for secure messaging. Give detailed, technically precise explanations.",
        enableMapsGrounding = false
    ),
    QUICK_ASSISTANT(
        id = "quick_assistant",
        title = "Quick Responder",
        subtitle = "Ultra-fast answers & summaries",
        iconEmoji = "⚡",
        defaultModel = GeminiModel.FLASH_LITE,
        systemInstruction = "You are a high-speed, direct AI assistant. Keep responses ultra-concise, punchy, and actionable. Avoid unnecessary fluff.",
        enableMapsGrounding = false
    ),
    GENERAL(
        id = "general",
        title = "General AI Assistant",
        subtitle = "Versatile conversation & task solver",
        iconEmoji = "✨",
        defaultModel = GeminiModel.FLASH,
        systemInstruction = "You are Gemini, a helpful, intelligent, and friendly AI assistant integrated into PrivateChat. Assist the user with any question, writing, brainstorming, or technical tasks with clarity and empathy.",
        enableMapsGrounding = false
    )
}

data class GeminiMessage(
    val id: String,
    val role: String, // "user" or "model"
    val text: String,
    val modelUsed: String = GeminiModel.FLASH.modelId,
    val personaId: String = GeminiPersona.GENERAL.id,
    val isGroundedWithMaps: Boolean = false,
    val placesFound: List<GroundedPlace> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

data class GroundedPlace(
    val title: String,
    val address: String? = null,
    val rating: String? = null,
    val uri: String? = null
)
