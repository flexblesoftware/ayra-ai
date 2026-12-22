package com.ayrashahid.android.automation

import com.ayrashahid.android.data.repository.MemoryRepository
import com.ayrashahid.android.data.repository.SkillRepository
import com.ayrashahid.android.domain.model.ActionExecutionResult
import com.ayrashahid.android.domain.model.NativeActionRequestDto
import com.ayrashahid.android.python_engine.PythonBridge
import kotlinx.serialization.json.jsonPrimitive

class SkillCoordinator(
    private val actionExecutor: AndroidActionExecutor,
    private val skillRepository: SkillRepository,
    private val memoryRepository: MemoryRepository,
    private val pythonBridge: PythonBridge
) {
    suspend fun executeAuthorizedAction(request: NativeActionRequestDto): ActionExecutionResult {
        val result = if (request.action == "MEMORY_OPERATION") {
            handleMemoryAction(request)
        } else {
            actionExecutor.execute(request.action, request.parameters)
        }

        val verified = pythonBridge.verifyNativeResult(
            taskId = request.taskId,
            success = result.success,
            message = result.message,
            error = if (result.success) null else result.message
        ).getOrNull()

        val finalOk = result.success && (verified?.verified ?: true)
        val statusLabel = if (finalOk) "success" else "failed"
        skillRepository.logExecution(request.taskId, request.skillId, statusLabel, result.message)
        return ActionExecutionResult(finalOk, verified?.summary ?: result.message, result.dataJson)
    }

    private suspend fun handleMemoryAction(request: NativeActionRequestDto): ActionExecutionResult {
        val op = request.parameters["operation"]?.jsonPrimitive?.content.orEmpty().lowercase()
        return when (op) {
            "save" -> {
                val content = request.parameters["content"]?.jsonPrimitive?.content.orEmpty()
                if (content.isBlank()) return ActionExecutionResult(false, "Nothing to save to memory.")
                memoryRepository.addManual("Instructions", content, importance = 0.95)
                ActionExecutionResult(true, "Saved to offline memory: $content")
            }
            "search" -> {
                val query = request.parameters["query"]?.jsonPrimitive?.content.orEmpty()
                val all = memoryRepository.getAllAsDtos()
                val ranked = pythonBridge.retrieveMemories(query, all, topK = 5).getOrNull()?.results.orEmpty()
                if (ranked.isEmpty()) {
                    ActionExecutionResult(true, "No matching memories found offline.")
                } else {
                    val text = ranked.joinToString("\n") { "• [${it.category}] ${it.content}" }
                    ActionExecutionResult(true, text)
                }
            }
            else -> ActionExecutionResult(false, "Unsupported memory operation: $op")
        }
    }
}
