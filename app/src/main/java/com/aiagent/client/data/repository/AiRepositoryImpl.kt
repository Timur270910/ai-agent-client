package com.aiagent.client.data.repository

import com.aiagent.client.domain.repository.AiRepository
import com.aiagent.client.domain.repository.ChatMessage
import com.aiagent.client.domain.repository.TokenUsage
import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Реализация репозитория AI с использованием Ktor клиента
 */
@Singleton
class AiRepositoryImpl @Inject constructor(
    private val secureStorage: com.aiagent.client.data.security.SecureStorage
) : AiRepository {
    
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }
    
    override suspend fun streamChat(
        messages: List<ChatMessage>,
        model: String
    ): Flow<Pair<String, TokenUsage?>> = flow {
        val baseUrl = secureStorage.getBaseUrl()
        val apiKey = secureStorage.getApiKey()
        
        if (apiKey.isNullOrEmpty()) {
            emit(Pair("Ошибка: API ключ не настроен", null))
            return@flow
        }
        
        try {
            client.post("$baseUrl/chat/completions") {
                contentType(ContentType.Application.Json)
                header("Authorization", "Bearer $apiKey")
                setBody(mapOf(
                    "model" to model,
                    "messages" to messages.map { mapOf("role" to it.role, "content" to it.content) },
                    "stream" to true
                ))
            }.bodyAsText().let { response ->
                // Парсим SSE поток
                val lines = response.split("\n")
                var accumulatedContent = ""
                
                for (line in lines) {
                    val trimmed = line.trim()
                    if (trimmed.startsWith("data: ")) {
                        val data = trimmed.substring(6)
                        if (data == "[DONE]") break
                        
                        try {
                            val jsonElement = Json.parseToJsonElement(data)
                            val choices = jsonElement.jsonObject["choices"]?.jsonArray
                            val delta = choices?.firstOrNull()?.jsonObject?.get("delta")?.jsonObject
                            val content = delta?.get("content")?.jsonPrimitive?.content ?: ""
                            
                            if (content.isNotEmpty()) {
                                accumulatedContent += content
                                emit(Pair(content, null))
                            }
                            
                            // Проверяем usage
                            val usage = jsonElement.jsonObject["usage"]?.jsonObject
                            if (usage != null) {
                                val tokenUsage = TokenUsage(
                                    promptTokens = usage["prompt_tokens"]?.jsonPrimitive?.intOrNull ?: 0,
                                    completionTokens = usage["completion_tokens"]?.jsonPrimitive?.intOrNull ?: 0,
                                    totalTokens = usage["total_tokens"]?.jsonPrimitive?.intOrNull ?: 0
                                )
                                emit(Pair("", tokenUsage))
                            }
                        } catch (e: Exception) {
                            Timber.e(e, "Ошибка парсинга SSE")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Ошибка запроса к AI API")
            emit(Pair("Ошибка соединения: ${e.message}", null))
        }
    }
    
    override suspend fun checkConnection(baseUrl: String, apiKey: String): Result<Unit> {
        return try {
            client.get("$baseUrl/models") {
                header("Authorization", "Bearer $apiKey")
            }.let { response ->
                if (response.status.isSuccess()) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("HTTP ${response.status}"))
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Ошибка проверки подключения")
            Result.failure(e)
        }
    }
}
