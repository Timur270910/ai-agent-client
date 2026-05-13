package com.aiagent.client.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Сущность для хранения истории чата в Room
 */
@Entity(tableName = "chat_history")
data class ChatHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val role: String, // "user" или "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val sessionId: String = "default"
)
