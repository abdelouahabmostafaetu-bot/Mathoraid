package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProviderProfileDao {
    @Query("SELECT * FROM provider_profiles ORDER BY isActive DESC, id DESC")
    fun observeAllProfiles(): Flow<List<ProviderProfileEntity>>

    @Query("SELECT * FROM provider_profiles WHERE isActive = 1 LIMIT 1")
    fun observeActiveProfile(): Flow<ProviderProfileEntity?>

    @Query("SELECT * FROM provider_profiles WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveProfile(): ProviderProfileEntity?

    @Query("SELECT * FROM provider_profiles WHERE id = :id LIMIT 1")
    suspend fun getProfileById(id: Long): ProviderProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProviderProfileEntity): Long

    @Query("UPDATE provider_profiles SET isActive = 0")
    suspend fun clearAllActive()

    @Query("UPDATE provider_profiles SET isActive = 1 WHERE id = :id")
    suspend fun markActive(id: Long)

    @Transaction
    suspend fun saveAndActivate(profile: ProviderProfileEntity): Long {
        clearAllActive()
        val id = upsertProfile(profile.copy(isActive = true))
        markActive(id)
        return id
    }

    @Transaction
    suspend fun setActiveProfile(id: Long) {
        clearAllActive()
        markActive(id)
    }

    @Query("DELETE FROM provider_profiles WHERE id = :id")
    suspend fun deleteProfile(id: Long)
}

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY isPinned DESC, updatedAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getConversationById(id: Long): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Update
    suspend fun updateConversation(conversation: ConversationEntity)

    @Query("UPDATE conversations SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTitleAndTimestamp(id: Long, title: String, updatedAt: Long)

    @Query("UPDATE conversations SET updatedAt = :updatedAt, modelId = :modelId WHERE id = :id")
    suspend fun touchConversation(id: Long, updatedAt: Long, modelId: String)

    @Query("UPDATE conversations SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: Long)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, id ASC")
    suspend fun getMessagesSnapshot(conversationId: Long): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query(
        "UPDATE messages SET content = :content, reasoning = :reasoning, latencyMs = :latencyMs, " +
            "tokensPerSec = :tokensPerSec, isError = :isError WHERE id = :id"
    )
    suspend fun updateAssistantMessage(
        id: Long,
        content: String,
        reasoning: String,
        latencyMs: Long,
        tokensPerSec: Double,
        isError: Boolean
    )

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)
}
