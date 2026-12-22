package com.ayrashahid.android.data.repository

import com.ayrashahid.android.data.local.ConversationDao
import com.ayrashahid.android.data.local.ConversationEntity
import com.ayrashahid.android.data.local.MessageEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ConversationRepository(private val dao: ConversationDao) {

    fun observeConversations(): Flow<List<ConversationEntity>> = dao.observeAll()
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> = dao.observeMessages(conversationId)

    suspend fun ensureConversation(id: String, title: String, personaId: String): String {
        val now = System.currentTimeMillis()
        dao.upsertConversation(
            ConversationEntity(
                id = id,
                title = title.take(60).ifBlank { "New Conversation" },
                personaId = personaId,
                createdAt = now,
                updatedAt = now
            )
        )
        return id
    }

    suspend fun appendMessage(
        conversationId: String,
        role: String,
        content: String,
        isVoice: Boolean = false,
        status: String = "sent"
    ): MessageEntity {
        val entity = MessageEntity(
            id = UUID.randomUUID().toString(),
            conversationId = conversationId,
            role = role,
            content = content,
            timestamp = System.currentTimeMillis(),
            isVoice = isVoice,
            status = status
        )
        dao.upsertMessage(entity)
        return entity
    }

    suspend fun updateMessage(entity: MessageEntity) = dao.upsertMessage(entity)

    suspend fun clearAll() {
        dao.clearAllMessages()
        dao.clearAllConversations()
    }

    suspend fun deleteConversation(conversationId: String) {
        dao.deleteMessagesFor(conversationId)
        dao.deleteConversation(conversationId)
    }
}
