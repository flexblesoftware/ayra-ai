package com.ayrashahid.android.gemini

import com.ayrashahid.android.domain.model.GeminiProtocol
import com.ayrashahid.android.domain.model.GeminiSessionEvent
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

class SessionManager(
    private val bidiAdapter: BidiGenerateContentAdapter,
    private val restAdapter: LiveInteractionsAdapter,
    private val authManager: AuthenticationManager,
    private val registry: ModelRegistry,
    private val connectionManager: ConnectionManager
) {
    val liveEvents: SharedFlow<GeminiSessionEvent> = bidiAdapter.events

    suspend fun startLiveSession(
        modelId: String,
        voiceName: String,
        systemInstruction: String,
        functionDeclarations: JsonArray?,
        resumptionHandle: String?
    ): Result<Unit> {
        if (!connectionManager.isNetworkAvailable()) {
            return Result.failure(IllegalStateException("No validated internet connection available for Gemini Live."))
        }
        val info = registry.getModel(modelId)
        if (info != null && info.protocol == GeminiProtocol.LIVE_INTERACTIONS_REST.name) {
            return Result.failure(
                IllegalStateException("Model '$modelId' uses REST generateContent, not BidiGenerateContent WebSocket.")
            )
        }
        val key = authManager.getApiKey()
        val token = authManager.getEphemeralToken()
        if (key.isNullOrBlank() && token.isNullOrBlank()) {
            return Result.failure(IllegalStateException("No Gemini API key configured. Open Settings → Gemini API Key."))
        }
        bidiAdapter.connect(key, token, modelId, voiceName, systemInstruction, functionDeclarations, resumptionHandle)
        return Result.success(Unit)
    }

    fun sendAudioChunk(bytes: ByteArray) = bidiAdapter.sendPcm16Audio(bytes)
    fun sendLiveText(text: String) = bidiAdapter.sendClientText(text)
    fun sendToolResponse(callId: String, name: String, responseObj: JsonObject) =
        bidiAdapter.sendToolResponse(callId, name, responseObj)

    suspend fun sendRestTurn(modelId: String, systemInstruction: String, text: String): Result<String> {
        if (!connectionManager.isNetworkAvailable()) {
            return Result.failure(IllegalStateException("Offline: Gemini cloud calls require internet access."))
        }
        val key = authManager.getApiKey()
            ?: return Result.failure(IllegalStateException("Gemini API key is not configured."))
        return restAdapter.generateText(key, modelId, systemInstruction, text)
    }

    fun isLiveConnected(): Boolean = bidiAdapter.isConnected
    fun stopLiveSession(reason: String = "Stopped by user") = bidiAdapter.disconnect(reason)
}
