package com.ayrashahid.android.gemini

import com.ayrashahid.android.domain.model.GeminiModelInfo
import com.ayrashahid.android.domain.model.GeminiProtocol
import com.ayrashahid.android.domain.model.GeminiVoiceOption
import com.ayrashahid.android.domain.model.ModelVerificationStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Registry of requested and dynamically discovered Gemini models.
 * No requested identifier is marked verified until a real live API check confirms it.
 */
class ModelRegistry {

    private val initialRequestedModels = listOf(
        GeminiModelInfo(
            id = "gemini-3.8-live",
            displayName = "gemini-3.8-live (Requested)",
            description = "Requested real-time voice identifier. Requires live verification with your Gemini API key.",
            isRequestedIdentifier = true,
            protocol = GeminiProtocol.UNKNOWN.name,
            status = ModelVerificationStatus.UNVERIFIED.name
        ),
        GeminiModelInfo(
            id = "gemini-4-live",
            displayName = "gemini-4-live (Requested)",
            description = "Requested real-time voice identifier. Requires live verification with your Gemini API key.",
            isRequestedIdentifier = true,
            protocol = GeminiProtocol.UNKNOWN.name,
            status = ModelVerificationStatus.UNVERIFIED.name
        ),
        GeminiModelInfo(
            id = "gemini-live-1",
            displayName = "gemini-live-1 (Requested)",
            description = "Requested Live identifier. Protocol compatibility must be verified live against the API.",
            isRequestedIdentifier = true,
            protocol = GeminiProtocol.UNKNOWN.name,
            status = ModelVerificationStatus.UNVERIFIED.name
        ),
        GeminiModelInfo(
            id = "gemini-live-duplex-1",
            displayName = "gemini-live-duplex-1 (Requested)",
            description = "Requested duplex Live identifier. Verify protocol and availability via Test Connection.",
            isRequestedIdentifier = true,
            protocol = GeminiProtocol.UNKNOWN.name,
            status = ModelVerificationStatus.UNVERIFIED.name
        )
    )

    private val _models = MutableStateFlow<List<GeminiModelInfo>>(initialRequestedModels)
    val models: StateFlow<List<GeminiModelInfo>> = _models.asStateFlow()

    val voiceOptions: List<GeminiVoiceOption> = listOf(
        GeminiVoiceOption("Aoede", "Prebuilt Gemini voice (preview timbre before assuming voice characteristics)."),
        GeminiVoiceOption("Kore", "Prebuilt Gemini voice (preview timbre before assuming voice characteristics)."),
        GeminiVoiceOption("Leda", "Prebuilt Gemini voice (preview timbre before assuming voice characteristics)."),
        GeminiVoiceOption("Zephyr", "Prebuilt Gemini voice (preview timbre before assuming voice characteristics)."),
        GeminiVoiceOption("Callirrhoe", "Prebuilt Gemini voice (verify availability for the chosen model)."),
        GeminiVoiceOption("Autonoe", "Prebuilt Gemini voice (verify availability for the chosen model)."),
        GeminiVoiceOption("Despina", "Prebuilt Gemini voice (verify availability for the chosen model)."),
        GeminiVoiceOption("Erinome", "Prebuilt Gemini voice (verify availability for the chosen model).")
    )

    fun getModel(id: String): GeminiModelInfo? = _models.value.firstOrNull { it.id == id }

    fun updateModels(updated: List<GeminiModelInfo>) {
        _models.value = updated
    }

    fun upsertModel(info: GeminiModelInfo) {
        val current = _models.value.toMutableList()
        val idx = current.indexOfFirst { it.id == info.id }
        if (idx >= 0) current[idx] = info else current.add(info)
        _models.value = current
    }

    fun resetVerification() {
        _models.value = initialRequestedModels
    }
}
