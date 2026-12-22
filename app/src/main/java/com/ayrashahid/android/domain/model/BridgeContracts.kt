package com.ayrashahid.android.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class BridgeMemoryDto(
    val id: String,
    val category: String,
    val content: String,
    val keywords: List<String> = emptyList(),
    val importance: Double = 0.5,
    @SerialName("created_at") val createdAt: Long = 0L,
    @SerialName("last_accessed_at") val lastAccessedAt: Long = 0L,
    @SerialName("access_count") val accessCount: Int = 0,
    val source: String = "extraction",
    val score: Double = 0.0
)

@Serializable
data class BridgePersonaDto(
    val id: String,
    val name: String,
    val description: String = "",
    val traits: List<String> = emptyList(),
    @SerialName("behavior_instructions") val behaviorInstructions: String = "",
    @SerialName("speaking_style") val speakingStyle: String = "",
    val language: String = "en-IN",
    @SerialName("emotional_expressions") val emotionalExpressions: String = "warm",
    @SerialName("response_length") val responseLength: String = "balanced",
    val gender: String = "female"
)

@Serializable
data class NativeActionRequestDto(
    @SerialName("request_id") val requestId: String = "",
    @SerialName("task_id") val taskId: String = "",
    @SerialName("step_id") val stepId: String = "",
    @SerialName("skill_id") val skillId: String = "",
    val action: String = "",
    val parameters: JsonObject = JsonObject(emptyMap()),
    @SerialName("required_permissions") val requiredPermissions: List<String> = emptyList(),
    @SerialName("requires_confirmation") val requiresConfirmation: Boolean = false,
    @SerialName("confirmation_prompt") val confirmationPrompt: String = "",
    @SerialName("risk_level") val riskLevel: String = "low"
)

@Serializable
data class BridgeErrorDto(
    val code: String = "ERROR",
    val message: String = "",
    val trace: String = ""
)

@Serializable
data class PythonTaskResponse(
    val ok: Boolean = false,
    @SerialName("request_id") val requestId: String = "",
    @SerialName("task_id") val taskId: String = "",
    val status: String = "failed",
    val intent: String = "unknown",
    val confidence: Double = 0.0,
    @SerialName("reply_hint") val replyHint: String = "",
    @SerialName("system_instruction") val systemInstruction: String = "",
    @SerialName("native_actions") val nativeActions: List<NativeActionRequestDto> = emptyList(),
    @SerialName("relevant_memories") val relevantMemories: List<BridgeMemoryDto> = emptyList(),
    @SerialName("extracted_memories") val extractedMemories: List<BridgeMemoryDto> = emptyList(),
    val progress: List<String> = emptyList(),
    @SerialName("requires_llm") val requiresLlm: Boolean = true,
    val error: BridgeErrorDto? = null
)

@Serializable
data class PythonHealthResponse(
    val ok: Boolean = false,
    val engine: String = "",
    val version: String = "",
    @SerialName("python_version") val pythonVersion: String = "",
    val platform: String = "",
    @SerialName("skills_registered") val skillsRegistered: Int = 0,
    @SerialName("skills_enabled") val skillsEnabled: Int = 0,
    val error: BridgeErrorDto? = null
)

@Serializable
data class PythonSkillDto(
    @SerialName("skill_id") val skillId: String,
    val name: String,
    val description: String,
    val action: String,
    @SerialName("required_permissions") val requiredPermissions: List<String> = emptyList(),
    @SerialName("risk_level") val riskLevel: String = "low",
    @SerialName("requires_confirmation") val requiresConfirmation: Boolean = false,
    @SerialName("is_native") val isNative: Boolean = true,
    val enabled: Boolean = true,
    val category: String = "device"
)

@Serializable
data class PythonSkillsListResponse(
    val ok: Boolean = false,
    val skills: List<PythonSkillDto> = emptyList()
)

@Serializable
data class PythonExtractResponse(
    val ok: Boolean = false,
    val extracted: List<BridgeMemoryDto> = emptyList()
)

@Serializable
data class PythonRetrieveResponse(
    val ok: Boolean = false,
    val results: List<BridgeMemoryDto> = emptyList()
)

@Serializable
data class PythonToolRouteResponse(
    val ok: Boolean = false,
    val allowed: Boolean = false,
    @SerialName("is_native") val isNative: Boolean = false,
    @SerialName("native_action") val nativeAction: NativeActionRequestDto? = null,
    val result: JsonObject? = null,
    val error: String? = null
)

@Serializable
data class PythonVerifyResponse(
    val ok: Boolean = false,
    @SerialName("task_id") val taskId: String = "",
    val verified: Boolean = false,
    val error: String? = null,
    val summary: String = ""
)

data class ActionExecutionResult(
    val success: Boolean,
    val message: String,
    val dataJson: String = "{}"
)
