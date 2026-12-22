package com.ayrashahid.android.data.repository

import com.ayrashahid.android.data.local.MemoryDao
import com.ayrashahid.android.data.local.MemoryEntity
import com.ayrashahid.android.domain.model.BridgeMemoryDto
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class MemoryRepository(private val dao: MemoryDao) {

    fun observeAll(): Flow<List<MemoryEntity>> = dao.observeAll()
    fun observeCount(): Flow<Int> = dao.observeCount()

    fun search(query: String): Flow<List<MemoryEntity>> =
        if (query.isBlank()) dao.observeAll() else dao.search(query.trim())

    suspend fun getAllAsDtos(): List<BridgeMemoryDto> = dao.getAll().map { it.toDto() }

    suspend fun saveDtos(items: List<BridgeMemoryDto>) {
        if (items.isEmpty()) return
        dao.upsertAll(items.map { it.toEntity() })
    }

    suspend fun addManual(category: String, content: String, importance: Double = 0.85) {
        val now = System.currentTimeMillis()
        val keywords = content.lowercase()
            .split(Regex("[^a-z0-9\\u0900-\\u097f]+"))
            .filter { it.length > 2 }
            .distinct()
            .take(12)
            .joinToString(",")
        dao.upsert(
            MemoryEntity(
                id = UUID.randomUUID().toString(),
                category = category,
                content = content.trim(),
                keywordsCsv = keywords,
                importance = importance.coerceIn(0.1, 1.0),
                createdAt = now,
                lastAccessedAt = now,
                accessCount = 0,
                source = "manual"
            )
        )
    }

    suspend fun update(entity: MemoryEntity, newContent: String, newCategory: String) {
        dao.update(
            entity.copy(
                content = newContent.trim(),
                category = newCategory,
                lastAccessedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun delete(entity: MemoryEntity) = dao.delete(entity)
    suspend fun clearAll() = dao.clearAll()

    private fun MemoryEntity.toDto(): BridgeMemoryDto = BridgeMemoryDto(
        id = id,
        category = category,
        content = content,
        keywords = keywordsCsv.split(",").filter { it.isNotBlank() },
        importance = importance,
        createdAt = createdAt,
        lastAccessedAt = lastAccessedAt,
        accessCount = accessCount,
        source = source
    )

    private fun BridgeMemoryDto.toEntity(): MemoryEntity = MemoryEntity(
        id = id.ifBlank { UUID.randomUUID().toString() },
        category = category,
        content = content,
        keywordsCsv = keywords.joinToString(","),
        importance = importance,
        createdAt = if (createdAt > 0) createdAt else System.currentTimeMillis(),
        lastAccessedAt = if (lastAccessedAt > 0) lastAccessedAt else System.currentTimeMillis(),
        accessCount = accessCount,
        source = source
    )
}
