package com.example.data.repository

import com.example.data.local.ConversationDao
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageDao
import com.example.data.local.MessageEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.ProviderProfileDao
import com.example.data.local.ProviderProfileEntity
import com.example.data.local.UserPreferences
import com.example.data.remote.AiStreamClient
import com.example.data.remote.ConnectionTestResult
import com.example.data.remote.StreamEvent
import com.example.domain.model.AiProviderType
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import kotlinx.coroutines.flow.Flow

class MidadRepository(
    private val profileDao: ProviderProfileDao,
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val preferencesRepository: PreferencesRepository,
    private val streamClient: AiStreamClient
) {
    val profiles: Flow<List<ProviderProfileEntity>> = profileDao.observeAllProfiles()
    val activeProfile: Flow<ProviderProfileEntity?> = profileDao.observeActiveProfile()
    val conversations: Flow<List<ConversationEntity>> = conversationDao.observeConversations()
    val preferences: Flow<UserPreferences> = preferencesRepository.preferences

    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        messageDao.observeMessages(conversationId)

    suspend fun getMessagesSnapshot(conversationId: Long): List<MessageEntity> =
        messageDao.getMessagesSnapshot(conversationId)

    suspend fun getActiveProfile(): ProviderProfileEntity? =
        profileDao.getActiveProfile()

    suspend fun saveAndActivateProfile(profile: ProviderProfileEntity): Long =
        profileDao.saveAndActivate(profile)

    suspend fun setActiveProfile(id: Long) =
        profileDao.setActiveProfile(id)

    suspend fun deleteProfile(id: Long) =
        profileDao.deleteProfile(id)

    suspend fun createConversation(
        title: String,
        providerProfileId: Long?,
        modelId: String
    ): Long {
        val now = System.currentTimeMillis()
        return conversationDao.insertConversation(
            ConversationEntity(
                title = title,
                providerProfileId = providerProfileId,
                modelId = modelId,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateConversationTitle(conversationId: Long, title: String) {
        conversationDao.updateTitleAndTimestamp(
            id = conversationId,
            title = title,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun touchConversation(conversationId: Long, modelId: String) {
        conversationDao.touchConversation(
            id = conversationId,
            updatedAt = System.currentTimeMillis(),
            modelId = modelId
        )
    }

    suspend fun togglePinConversation(conversationId: Long, pinned: Boolean) {
        conversationDao.setPinned(conversationId, pinned)
    }

    suspend fun deleteConversation(conversationId: Long) {
        conversationDao.deleteConversation(conversationId)
    }

    suspend fun insertMessage(message: MessageEntity): Long =
        messageDao.insertMessage(message)

    suspend fun updateAssistantMessage(
        id: Long,
        content: String,
        reasoning: String,
        latencyMs: Long,
        tokensPerSec: Double,
        isError: Boolean
    ) {
        messageDao.updateAssistantMessage(
            id = id,
            content = content,
            reasoning = reasoning,
            latencyMs = latencyMs,
            tokensPerSec = tokensPerSec,
            isError = isError
        )
    }

    suspend fun deleteMessage(id: Long) =
        messageDao.deleteMessage(id)

    fun streamChat(
        profile: ProviderProfileEntity,
        history: List<MessageEntity>,
        streamingEnabled: Boolean,
        language: AppLanguage
    ): Flow<StreamEvent> = streamClient.streamChat(
        profile = profile,
        history = history,
        streamingEnabled = streamingEnabled,
        language = language
    )

    suspend fun testConnectionAndFetchModels(
        provider: AiProviderType,
        apiKey: String,
        baseUrl: String,
        modelId: String,
        language: AppLanguage
    ): ConnectionTestResult = streamClient.testConnectionAndFetchModels(
        provider = provider,
        apiKey = apiKey,
        baseUrl = baseUrl,
        modelId = modelId,
        language = language
    )

    suspend fun setLanguage(language: AppLanguage) = preferencesRepository.setLanguage(language)
    suspend fun setThemeMode(themeMode: AppThemeMode) = preferencesRepository.setThemeMode(themeMode)
    suspend fun setStreamingEnabled(enabled: Boolean) = preferencesRepository.setStreamingEnabled(enabled)
}
