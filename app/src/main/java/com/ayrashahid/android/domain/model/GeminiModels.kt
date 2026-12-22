package com.ayrashahid.android.domain.model

import kotlinx.serialization.Serializable

enum class ModelVerificationStatus(val label: String) {
    UNVERIFIED("Unverified — Run Live Test"),
    VERIFIED_BIDI("Verified (BidiGenerateContent)"),
    VERIFIED_REST("Verified (REST / Non-Live)"),
    UNSUPPORTED("Unsupported / Unavailable"),
    AUTH_ERROR("Authentication Error"),
    ERROR("Check Failed")
}

enum class GeminiProtocol(val label: String) {
    BIDI_GENERATE_CONTENT("BidiGenerateContent WebSocket"),
    LIVE_INTERACTIONS_REST("REST generateContent / SSE"),
    UNKNOWN("Unverified Protocol")
}

@Serializable
data class GeminiModelInfo(
    val id: String,
    val displayName: String,
    val description: String,
    val isRequestedIdentifier: Boolean = false,
    val protocol: String = GeminiProtocol.UNKNOWN.name,
    val status: String = ModelVerificationStatus.UNVERIFIED.name,
    val supportsAudioInput: Boolean = false,
    val supportsAudioOutput: Boolean = false,
    val supportedMethods: List<String> = emptyList(),
    val diagnosticMessage: String = "Not tested yet. Supply an API key and run Test Connection / Verify.",
    val latencyMs: Long? = null,
    val endpoint: String = ""
)

@Serializable
data class GeminiVoiceOption(
    val name: String,
    val description: String,
    val genderVerified: Boolean = false,
    val note: String = "Verify timbre and availability against official Gemini Live voice docs using live preview; gender is not assumed solely from voice name."
)

sealed interface GeminiSessionEvent {
    data object Connecting : GeminiSessionEvent
    data object Connected : GeminiSessionEvent
    data object SetupComplete : GeminiSessionEvent
    data class TextDelta(val text: String, val isUserTranscript: Boolean = false) : GeminiSessionEvent
    data class AudioChunk(val pcm24kHz: ByteArray, val rmsAmplitude: Float) : GeminiSessionEvent
    data class ToolCallRequested(val callId: String, val name: String, val argsJson: String) : GeminiSessionEvent
    data class ToolCallCancelled(val ids: List<String>) : GeminiSessionEvent
    data object Interrupted : GeminiSessionEvent
    data object TurnComplete : GeminiSessionEvent
    data class ResumptionToken(val handle: String) : GeminiSessionEvent
    data class GoAway(val timeLeft: String) : GeminiSessionEvent
    data class Error(val message: String, val recoverable: Boolean) : GeminiSessionEvent
    data class Closed(val reason: String) : GeminiSessionEvent
}
