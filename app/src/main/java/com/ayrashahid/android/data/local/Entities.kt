package com.ayrashahid.android.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val personaId: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "messages",
    indices = [Index("conversationId")]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String,
    val content: String,
    val timestamp: Long,
    val isVoice: Boolean = false,
    val status: String = "sent"
)

@Entity(
    tableName = "memories",
    indices = [Index("category"), Index("importance")]
)
data class MemoryEntity(
    @PrimaryKey val id: String,
    val category: String,
    val content: String,
    val keywordsCsv: String,
    val importance: Double,
    val createdAt: Long,
    val lastAccessedAt: Long,
    val accessCount: Int,
    val source: String
)

@Entity(tableName = "personas")
data class PersonaEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val traitsCsv: String,
    val behaviorInstructions: String,
    val speakingStyle: String,
    val language: String,
    val emotionalExpressions: String,
    val voiceName: String,
    val responseLength: String,
    val conversationPreference: String,
    val memoryEnabled: Boolean,
    val isCustom: Boolean,
    val gender: String = "female"
)

@Entity(tableName = "skill_configs")
data class SkillConfigEntity(
    @PrimaryKey val skillId: String,
    val name: String,
    val description: String,
    val category: String,
    val riskLevel: String,
    val requiresConfirmation: Boolean,
    val enabled: Boolean,
    val lastStatus: String = "ready",
    val lastExecutedAt: Long = 0L
)

@Entity(tableName = "execution_logs")
data class ExecutionLogEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val skillId: String,
    val status: String,
    val detail: String,
    val timestamp: Long
)
