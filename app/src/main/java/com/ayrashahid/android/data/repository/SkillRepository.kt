package com.ayrashahid.android.data.repository

import com.ayrashahid.android.data.local.ExecutionLogEntity
import com.ayrashahid.android.data.local.SkillConfigEntity
import com.ayrashahid.android.data.local.SkillDao
import com.ayrashahid.android.domain.model.PythonSkillDto
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class SkillRepository(private val dao: SkillDao) {

    fun observeSkills(): Flow<List<SkillConfigEntity>> = dao.observeAll()
    fun observeLogs(): Flow<List<ExecutionLogEntity>> = dao.observeLogs()

    suspend fun syncFromPython(skills: List<PythonSkillDto>) {
        val existingMap = dao.getAll().associateBy { it.skillId }
        val entities = skills.map { dto ->
            val existing = existingMap[dto.skillId]
            SkillConfigEntity(
                skillId = dto.skillId,
                name = dto.name,
                description = dto.description,
                category = dto.category,
                riskLevel = dto.riskLevel,
                requiresConfirmation = dto.requiresConfirmation,
                enabled = existing?.enabled ?: dto.enabled,
                lastStatus = existing?.lastStatus ?: "ready",
                lastExecutedAt = existing?.lastExecutedAt ?: 0L
            )
        }
        dao.upsertAll(entities)
    }

    suspend fun getEnabledMap(): Map<String, Boolean> =
        dao.getAll().associate { it.skillId to it.enabled }

    suspend fun setEnabled(skillId: String, enabled: Boolean) = dao.setEnabled(skillId, enabled)

    suspend fun logExecution(taskId: String, skillId: String, status: String, detail: String) {
        val now = System.currentTimeMillis()
        dao.updateStatus(skillId, status, now)
        dao.insertLog(
            ExecutionLogEntity(
                id = UUID.randomUUID().toString(),
                taskId = taskId,
                skillId = skillId,
                status = status,
                detail = detail.take(400),
                timestamp = now
            )
        )
    }

    suspend fun clearLogs() = dao.clearLogs()
}
