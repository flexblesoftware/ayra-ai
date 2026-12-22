package com.ayrashahid.android.data.repository

import com.ayrashahid.android.data.local.PersonaDao
import com.ayrashahid.android.data.local.PersonaEntity
import com.ayrashahid.android.domain.model.BuiltInPersonas
import com.ayrashahid.android.domain.model.PersonaConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class PersonaRepository(private val dao: PersonaDao) {

    fun observeAll(): Flow<List<PersonaConfig>> =
        dao.observeAll().map { list -> list.map { it.toModel() } }

    suspend fun seedBuiltInsIfNeeded() {
        dao.insertAllIgnore(BuiltInPersonas.all.map { it.toEntity() })
    }

    suspend fun getById(id: String): PersonaConfig =
        dao.getById(id)?.toModel() ?: BuiltInPersonas.all.first { it.id == "friendly" }

    suspend fun save(persona: PersonaConfig) {
        dao.upsert(persona.copy(gender = "female").toEntity())
    }

    suspend fun duplicate(source: PersonaConfig): PersonaConfig {
        val copy = source.copy(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = "${source.name} Copy",
            isCustom = true,
            gender = "female"
        )
        dao.upsert(copy.toEntity())
        return copy
    }

    suspend fun deleteCustom(id: String) = dao.deleteCustom(id)

    private fun PersonaEntity.toModel(): PersonaConfig = PersonaConfig(
        id = id,
        name = name,
        description = description,
        traits = traitsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        behaviorInstructions = behaviorInstructions,
        speakingStyle = speakingStyle,
        language = language,
        emotionalExpressions = emotionalExpressions,
        voiceName = voiceName,
        responseLength = responseLength,
        conversationPreference = conversationPreference,
        memoryEnabled = memoryEnabled,
        isCustom = isCustom,
        gender = "female"
    )

    private fun PersonaConfig.toEntity(): PersonaEntity = PersonaEntity(
        id = id,
        name = name,
        description = description,
        traitsCsv = traits.joinToString(","),
        behaviorInstructions = behaviorInstructions,
        speakingStyle = speakingStyle,
        language = language,
        emotionalExpressions = emotionalExpressions,
        voiceName = voiceName,
        responseLength = responseLength,
        conversationPreference = conversationPreference,
        memoryEnabled = memoryEnabled,
        isCustom = isCustom,
        gender = "female"
    )
}
