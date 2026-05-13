package com.aiagent.client.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * DAO для работы с историей чата
 */
@Dao
interface ChatHistoryDao {
    
    @Query("SELECT * FROM chat_history WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun getHistory(sessionId: String): Flow<List<ChatHistoryEntity>>
    
    @Query("SELECT * FROM chat_history ORDER BY timestamp DESC LIMIT 50")
    suspend fun getRecentHistory(): List<ChatHistoryEntity>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatHistoryEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<ChatHistoryEntity>)
    
    @Query("DELETE FROM chat_history WHERE sessionId = :sessionId")
    suspend fun clearSession(sessionId: String)
    
    @Query("DELETE FROM chat_history")
    suspend fun clearAll()
}
