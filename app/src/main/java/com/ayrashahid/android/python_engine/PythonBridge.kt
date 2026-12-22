package com.ayrashahid.android.python_engine

import com.ayrashahid.android.domain.model.BridgeMemoryDto
import com.ayrashahid.android.domain.model.BridgePersonaDto
import com.ayrashahid.android.domain.model.PersonaConfig
import com.ayrashahid.android.domain.model.PythonExtractResponse
import com.ayrashahid.android.domain.model.PythonHealthResponse
import com.ayrashahid.android.domain.model.PythonRetrieveResponse
import com.ayrashahid.android.domain.model.PythonSkillsListResponse
import com.ayrashahid.android.domain.model.PythonTaskResponse
import com.ayrashahid.android.domain.model.PythonToolRouteResponse
import com.ayrashahid.android.domain.model.PythonVerifyResponse
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put

class PythonBridge(private val runtime: PythonRuntimeManager) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    suspend fun healthCheck(): Result<PythonHealthResponse> {
        return runtime.callBridge("health_check").mapCatching { raw ->
            val parsed = json.decodeFromString<PythonHealthResponse>(raw)
            if (parsed.ok) {
                runtime.markReady(parsed.pythonVersion, parsed.skillsRegistered)
            } else {
                runtime.markFailed(parsed.error?.message ?: "Health check returned not-ok")
            }
            parsed
        }.onFailure { err ->
            runtime.markFailed(err.message ?: "Python health check failed")
        }
    }

    suspend fun processTask(
        text: String,
        persona: PersonaConfig,
        memories: List<BridgeMemoryDto>,
        enabledSkills: Map<String, Boolean>,
        hasApiKey: Boolean,
        autoExtractMemory: Boolean
    ): Result<PythonTaskResponse> {
        val payload = buildJsonObject {
            put("text", text)
            put("has_api_key", hasApiKey)
            put("auto_extract_memory", autoExtractMemory)
            put("persona", json.encodeToJsonElement(persona.toBridgeDto()))
            put("memories", json.encodeToJsonElement(memories))
            put("enabled_skills", JsonObject(enabledSkills.mapValues { JsonPrimitive(it.value) }))
        }
        return runtime.callBridge("process_task", payload.toString()).mapCatching {
            json.decodeFromString<PythonTaskResponse>(it)
        }
    }

    suspend fun buildLiveContext(
        query: String,
        persona: PersonaConfig,
        memories: List<BridgeMemoryDto>,
        enabledSkills: Map<String, Boolean>
    ): Result<JsonObject> {
        val payload = buildJsonObject {
            put("query", query)
            put("persona", json.encodeToJsonElement(persona.toBridgeDto()))
            put("memories", json.encodeToJsonElement(memories))
            put("enabled_skills", JsonObject(enabledSkills.mapValues { JsonPrimitive(it.value) }))
        }
        return runtime.callBridge("build_live_context", payload.toString()).mapCatching {
            json.decodeFromString<JsonObject>(it)
        }
    }

    suspend fun extractMemories(
        text: String,
        existingMemories: List<BridgeMemoryDto>,
        autoExtractEnabled: Boolean
    ): Result<PythonExtractResponse> {
        val payload = buildJsonObject {
            put("text", text)
            put("auto_extract_enabled", autoExtractEnabled)
            put("memories", json.encodeToJsonElement(existingMemories))
        }
        return runtime.callBridge("extract_memories", payload.toString()).mapCatching {
            json.decodeFromString<PythonExtractResponse>(it)
        }
    }

    suspend fun retrieveMemories(
        query: String,
        memories: List<BridgeMemoryDto>,
        topK: Int = 8,
        category: String? = null
    ): Result<PythonRetrieveResponse> {
        val payload = buildJsonObject {
            put("query", query)
            put("top_k", topK)
            if (category != null) put("category", category)
            put("memories", json.encodeToJsonElement(memories))
        }
        return runtime.callBridge("retrieve_memories", payload.toString()).mapCatching {
            json.decodeFromString<PythonRetrieveResponse>(it)
        }
    }

    suspend fun listSkills(): Result<PythonSkillsListResponse> =
        runtime.callBridge("list_skills").mapCatching {
            json.decodeFromString<PythonSkillsListResponse>(it)
        }

    suspend fun setSkillEnabled(skillId: String, enabled: Boolean): Result<Boolean> =
        runtime.callBridge("set_skill_enabled", skillId, enabled).map { raw ->
            raw.contains("\"ok\": true") || raw.contains("\"ok\":true")
        }

    suspend fun routeToolCall(name: String, argsJson: String): Result<PythonToolRouteResponse> {
        val argsObj = runCatching { json.decodeFromString<JsonObject>(argsJson) }
            .getOrElse { JsonObject(emptyMap()) }
        val payload = buildJsonObject {
            put("name", name)
            put("args", argsObj)
        }
        return runtime.callBridge("route_tool_call", payload.toString()).mapCatching {
            json.decodeFromString<PythonToolRouteResponse>(it)
        }
    }

    suspend fun verifyNativeResult(taskId: String, success: Boolean, message: String, error: String?): Result<PythonVerifyResponse> {
        val payload = buildJsonObject {
            put("task_id", taskId)
            put("success", success)
            put("message", message)
            if (error != null) put("error", error)
        }
        return runtime.callBridge("verify_native_result", payload.toString()).mapCatching {
            json.decodeFromString<PythonVerifyResponse>(it)
        }
    }

    suspend fun cancelTask(taskId: String): Result<Boolean> =
        runtime.callBridge("cancel_task", taskId).map { raw ->
            raw.contains("\"ok\": true") || raw.contains("\"ok\":true")
        }

    private fun PersonaConfig.toBridgeDto(): BridgePersonaDto = BridgePersonaDto(
        id = id,
        name = name,
        description = description,
        traits = traits,
        behaviorInstructions = behaviorInstructions,
        speakingStyle = speakingStyle,
        language = language,
        emotionalExpressions = emotionalExpressions,
        responseLength = responseLength,
        gender = "female"
    )
}
