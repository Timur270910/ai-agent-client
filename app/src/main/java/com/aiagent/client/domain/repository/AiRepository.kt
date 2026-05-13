package com.aiagent.client.domain.repository

import kotlinx.serialization.Serializable

/**
 * Информация об использовании токенов
 */
@Serializable
data class TokenUsage(
    val promptTokens: Int,
    val completionTokens: Int,
    val totalTokens: Int
)

/**
 * Сообщение чата
 */
@Serializable
data class ChatMessage(
    val role: String, // "system", "user", "assistant"
    val content: String
)

/**
 * Интерфейс репозитория для работы с AI API
 */
interface AiRepository {
    
    /**
     * Отправить сообщение и получить потоковый ответ
     * Возвращает Flow пар (часть_текста, использование_токенов)
     */
    suspend fun streamChat(
        messages: List<ChatMessage>,
        model: String
    ): kotlinx.coroutines.flow.Flow<Pair<String, TokenUsage?>>
    
    /**
     * Проверить доступность API
     */
    suspend fun checkConnection(baseUrl: String, apiKey: String): Result<Unit>
}
