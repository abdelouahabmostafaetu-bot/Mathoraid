package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.MidadDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.ProviderProfileEntity
import com.example.data.local.UserPreferences
import com.example.data.remote.AiStreamClient
import com.example.data.remote.ConnectionTestResult
import com.example.data.remote.StreamEvent
import com.example.data.repository.MidadRepository
import com.example.domain.model.AiProviderType
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ActiveDestination {
    CHAT,
    VAULT
}

data class VaultEditorState(
    val editingProfileId: Long? = null,
    val selectedProvider: AiProviderType = AiProviderType.OPENAI,
    val apiKey: String = "",
    val baseUrl: String = AiProviderType.OPENAI.defaultBaseUrl,
    val modelId: String = AiProviderType.OPENAI.defaultModel,
    val systemPrompt: String = "",
    val temperature: Float = 0.7f,
    val maxTokens: Int = 4096,
    val fetchedModels: List<String> = emptyList(),
    val isTesting: Boolean = false,
    val testResult: ConnectionTestResult? = null
)

data class StreamingOverlay(
    val messageId: Long? = null,
    val content: String = "",
    val reasoning: String = "",
    val isGenerating: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class MidadViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MidadDatabase.getInstance(application)
    private val repository = MidadRepository(
        profileDao = database.providerProfileDao(),
        conversationDao = database.conversationDao(),
        messageDao = database.messageDao(),
        preferencesRepository = PreferencesRepository(application),
        streamClient = AiStreamClient()
    )

    val preferences: StateFlow<UserPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val activeProfile: StateFlow<ProviderProfileEntity?> = repository.activeProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val savedProfiles: StateFlow<List<ProviderProfileEntity>> = repository.profiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversations: StateFlow<List<ConversationEntity>> = repository.conversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val activeConversationId: StateFlow<Long?> = _activeConversationId.asStateFlow()

    private val _destination = MutableStateFlow(ActiveDestination.CHAT)
    val destination: StateFlow<ActiveDestination> = _destination.asStateFlow()

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private val _archiveSearchQuery = MutableStateFlow("")
    val archiveSearchQuery: StateFlow<String> = _archiveSearchQuery.asStateFlow()

    private val _streamingOverlay = MutableStateFlow(StreamingOverlay())
    val streamingOverlay: StateFlow<StreamingOverlay> = _streamingOverlay.asStateFlow()

    private val _vaultEditor = MutableStateFlow(VaultEditorState())
    val vaultEditor: StateFlow<VaultEditorState> = _vaultEditor.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val messages: StateFlow<List<MessageEntity>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredConversations: StateFlow<List<ConversationEntity>> = combine(
        conversations,
        _archiveSearchQuery
    ) { list, query ->
        val q = query.trim()
        if (q.isEmpty()) list else list.filter { it.title.contains(q, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var activeStreamJob: Job? = null

    fun onComposerTextChange(text: String) {
        _composerText.value = text
    }

    fun onArchiveSearchChange(query: String) {
        _archiveSearchQuery.value = query
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(text: String) {
        _snackbarMessage.value = text
    }

    fun openVault(preselectedProvider: AiProviderType? = null) {
        val current = activeProfile.value
        if (preselectedProvider != null) {
            val matchingSaved = savedProfiles.value.firstOrNull {
                AiProviderType.fromId(it.providerTypeId) == preselectedProvider
            }
            if (matchingSaved != null) {
                loadProfileIntoEditor(matchingSaved)
            } else {
                _vaultEditor.value = VaultEditorState(
                    selectedProvider = preselectedProvider,
                    baseUrl = preselectedProvider.defaultBaseUrl,
                    modelId = preselectedProvider.defaultModel
                )
            }
        } else if (current != null) {
            loadProfileIntoEditor(current)
        } else {
            _vaultEditor.value = VaultEditorState()
        }
        _destination.value = ActiveDestination.VAULT
    }

    fun loadProfileIntoEditor(profile: ProviderProfileEntity) {
        val provider = AiProviderType.fromId(profile.providerTypeId)
        _vaultEditor.value = VaultEditorState(
            editingProfileId = profile.id,
            selectedProvider = provider,
            apiKey = profile.apiKey,
            baseUrl = profile.baseUrl.ifBlank { provider.defaultBaseUrl },
            modelId = profile.selectedModel.ifBlank { provider.defaultModel },
            systemPrompt = profile.systemPrompt,
            temperature = profile.temperature,
            maxTokens = profile.maxTokens
        )
    }

    fun closeVault() {
        _destination.value = ActiveDestination.CHAT
    }

    fun selectProviderInVault(provider: AiProviderType) {
        val existing = savedProfiles.value.firstOrNull {
            AiProviderType.fromId(it.providerTypeId) == provider
        }
        if (existing != null) {
            loadProfileIntoEditor(existing)
        } else {
            _vaultEditor.update {
                it.copy(
                    editingProfileId = null,
                    selectedProvider = provider,
                    apiKey = "",
                    baseUrl = provider.defaultBaseUrl,
                    modelId = provider.defaultModel,
                    fetchedModels = emptyList(),
                    testResult = null
                )
            }
        }
    }

    fun updateVaultApiKey(key: String) {
        _vaultEditor.update { it.copy(apiKey = key, testResult = null) }
    }

    fun updateVaultBaseUrl(url: String) {
        _vaultEditor.update { it.copy(baseUrl = url, testResult = null) }
    }

    fun updateVaultModel(model: String) {
        _vaultEditor.update { it.copy(modelId = model) }
    }

    fun updateVaultSystemPrompt(prompt: String) {
        _vaultEditor.update { it.copy(systemPrompt = prompt) }
    }

    fun updateVaultTemperature(temp: Float) {
        _vaultEditor.update { it.copy(temperature = temp.coerceIn(0f, 1.5f)) }
    }

    fun testVaultConnection() {
        val state = _vaultEditor.value
        if (state.isTesting) return
        viewModelScope.launch {
            _vaultEditor.update { it.copy(isTesting = true, testResult = null) }
            val result = repository.testConnectionAndFetchModels(
                provider = state.selectedProvider,
                apiKey = state.apiKey,
                baseUrl = state.baseUrl,
                modelId = state.modelId,
                language = preferences.value.language
            )
            _vaultEditor.update { current ->
                current.copy(
                    isTesting = false,
                    testResult = result,
                    fetchedModels = if (result.fetchedModels.isNotEmpty()) result.fetchedModels else current.fetchedModels
                )
            }
        }
    }

    fun saveAndActivateVaultProfile() {
        val state = _vaultEditor.value
        val lang = preferences.value.language
        val trimmedKey = state.apiKey.trim()
        val trimmedUrl = state.baseUrl.trim().ifEmpty { state.selectedProvider.defaultBaseUrl }
        val trimmedModel = state.modelId.trim().ifEmpty { state.selectedProvider.defaultModel }

        if (trimmedKey.isEmpty() && state.selectedProvider != AiProviderType.CUSTOM) {
            _snackbarMessage.value = if (lang == AppLanguage.AR) {
                "يرجى لصق مفتاح API قبل الحفظ."
            } else {
                "Please enter an API key before saving."
            }
            return
        }

        viewModelScope.launch {
            val verifiedNow = state.testResult?.isSuccess == true
            val entity = ProviderProfileEntity(
                id = state.editingProfileId ?: 0L,
                providerTypeId = state.selectedProvider.id,
                displayName = state.selectedProvider.displayName,
                apiKey = trimmedKey,
                baseUrl = trimmedUrl,
                selectedModel = trimmedModel,
                systemPrompt = state.systemPrompt.trim(),
                temperature = state.temperature,
                maxTokens = state.maxTokens,
                isActive = true,
                lastVerifiedAt = if (verifiedNow) System.currentTimeMillis() else null,
                lastLatencyMs = if (verifiedNow) state.testResult?.latencyMs else null
            )
            repository.saveAndActivateProfile(entity)
            _destination.value = ActiveDestination.CHAT
            _snackbarMessage.value = if (lang == AppLanguage.AR) {
                "تم تفعيل ${state.selectedProvider.displayName} · $trimmedModel"
            } else {
                "Activated ${state.selectedProvider.displayName} · $trimmedModel"
            }
        }
    }

    fun activateSavedProfile(profile: ProviderProfileEntity) {
        viewModelScope.launch {
            repository.setActiveProfile(profile.id)
            loadProfileIntoEditor(profile)
        }
    }

    fun deleteSavedProfile(profileId: Long) {
        viewModelScope.launch {
            repository.deleteProfile(profileId)
            if (_vaultEditor.value.editingProfileId == profileId) {
                _vaultEditor.value = VaultEditorState()
            }
        }
    }

    fun switchActiveModel(modelId: String) {
        val current = activeProfile.value ?: return
        viewModelScope.launch {
            repository.saveAndActivateProfile(current.copy(selectedModel = modelId.trim()))
        }
    }

    fun startNewConversation() {
        stopGeneration()
        _activeConversationId.value = null
        _composerText.value = ""
    }

    fun selectConversation(conversationId: Long) {
        stopGeneration()
        _activeConversationId.value = conversationId
    }

    fun togglePinConversation(conversation: ConversationEntity) {
        viewModelScope.launch {
            repository.togglePinConversation(conversation.id, !conversation.isPinned)
        }
    }

    fun deleteConversation(conversationId: Long) {
        viewModelScope.launch {
            if (_activeConversationId.value == conversationId) {
                stopGeneration()
                _activeConversationId.value = null
            }
            repository.deleteConversation(conversationId)
        }
    }

    fun sendMessage(overrideText: String? = null) {
        val prompt = (overrideText ?: _composerText.value).trim()
        if (prompt.isEmpty() || _streamingOverlay.value.isGenerating) return

        val profile = activeProfile.value
        if (profile == null) {
            openVault()
            return
        }

        if (overrideText == null) {
            _composerText.value = ""
        }

        viewModelScope.launch {
            val existingConvId = _activeConversationId.value
            val conversationId = if (existingConvId == null) {
                val generatedTitle = prompt
                    .replace("\n", " ")
                    .trim()
                    .take(46)
                    .ifEmpty { if (preferences.value.language == AppLanguage.AR) "محادثة جديدة" else "New Chat" }
                val newId = repository.createConversation(
                    title = generatedTitle,
                    providerProfileId = profile.id,
                    modelId = profile.selectedModel
                )
                _activeConversationId.value = newId
                newId
            } else {
                repository.touchConversation(existingConvId, profile.selectedModel)
                existingConvId
            }

            repository.insertMessage(
                MessageEntity(
                    conversationId = conversationId,
                    role = "user",
                    content = prompt,
                    modelId = profile.selectedModel
                )
            )

            launchAssistantStream(conversationId = conversationId, profile = profile)
        }
    }

    fun regenerateAssistantMessage(message: MessageEntity) {
        if (_streamingOverlay.value.isGenerating) return
        val profile = activeProfile.value ?: run {
            openVault()
            return
        }
        val conversationId = message.conversationId
        viewModelScope.launch {
            repository.deleteMessage(message.id)
            launchAssistantStream(conversationId = conversationId, profile = profile)
        }
    }

    fun stopGeneration() {
        val currentOverlay = _streamingOverlay.value
        activeStreamJob?.cancel()
        activeStreamJob = null
        if (currentOverlay.isGenerating && currentOverlay.messageId != null) {
            val partialContent = currentOverlay.content
            val partialReasoning = currentOverlay.reasoning
            val msgId = currentOverlay.messageId
            _streamingOverlay.value = StreamingOverlay()
            viewModelScope.launch {
                val finalContent = partialContent.ifBlank {
                    if (preferences.value.language == AppLanguage.AR) "تم إيقاف التوليد." else "Generation stopped."
                }
                repository.updateAssistantMessage(
                    id = msgId,
                    content = finalContent,
                    reasoning = partialReasoning,
                    latencyMs = 0L,
                    tokensPerSec = 0.0,
                    isError = false
                )
            }
        } else {
            _streamingOverlay.value = StreamingOverlay()
        }
    }

    private fun launchAssistantStream(
        conversationId: Long,
        profile: ProviderProfileEntity
    ) {
        activeStreamJob?.cancel()
        activeStreamJob = viewModelScope.launch {
            val historySnapshot = repository.getMessagesSnapshot(conversationId)
            val placeholderId = repository.insertMessage(
                MessageEntity(
                    conversationId = conversationId,
                    role = "assistant",
                    content = "",
                    modelId = profile.selectedModel
                )
            )

            _streamingOverlay.value = StreamingOverlay(
                messageId = placeholderId,
                content = "",
                reasoning = "",
                isGenerating = true
            )

            val contentBuilder = StringBuilder()
            val reasoningBuilder = StringBuilder()
            var lastDbSyncTime = System.currentTimeMillis()

            try {
                repository.streamChat(
                    profile = profile,
                    history = historySnapshot,
                    streamingEnabled = preferences.value.streamingEnabled,
                    language = preferences.value.language
                ).collect { event ->
                    when (event) {
                        is StreamEvent.Delta -> {
                            if (event.textDelta.isNotEmpty()) {
                                contentBuilder.append(event.textDelta)
                            }
                            if (event.reasoningDelta.isNotEmpty()) {
                                reasoningBuilder.append(event.reasoningDelta)
                            }
                            _streamingOverlay.value = StreamingOverlay(
                                messageId = placeholderId,
                                content = contentBuilder.toString(),
                                reasoning = reasoningBuilder.toString(),
                                isGenerating = true
                            )
                            val now = System.currentTimeMillis()
                            if (now - lastDbSyncTime > 650L) {
                                lastDbSyncTime = now
                                repository.updateAssistantMessage(
                                    id = placeholderId,
                                    content = contentBuilder.toString(),
                                    reasoning = reasoningBuilder.toString(),
                                    latencyMs = 0L,
                                    tokensPerSec = 0.0,
                                    isError = false
                                )
                            }
                        }
                        is StreamEvent.Completed -> {
                            val finalText = contentBuilder.toString().ifBlank {
                                if (preferences.value.language == AppLanguage.AR) "لم يُرجِع النموذج نصاً."
                                else "The model returned an empty response."
                            }
                            repository.updateAssistantMessage(
                                id = placeholderId,
                                content = finalText,
                                reasoning = reasoningBuilder.toString(),
                                latencyMs = event.latencyMs,
                                tokensPerSec = event.tokensPerSec,
                                isError = false
                            )
                            repository.touchConversation(conversationId, profile.selectedModel)
                            _streamingOverlay.value = StreamingOverlay()
                        }
                        is StreamEvent.Error -> {
                            repository.updateAssistantMessage(
                                id = placeholderId,
                                content = event.message,
                                reasoning = reasoningBuilder.toString(),
                                latencyMs = 0L,
                                tokensPerSec = 0.0,
                                isError = true
                            )
                            _streamingOverlay.value = StreamingOverlay()
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                repository.updateAssistantMessage(
                    id = placeholderId,
                    content = e.localizedMessage ?: "Connection interrupted",
                    reasoning = reasoningBuilder.toString(),
                    latencyMs = 0L,
                    tokensPerSec = 0.0,
                    isError = true
                )
                _streamingOverlay.value = StreamingOverlay()
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun setThemeMode(themeMode: AppThemeMode) {
        viewModelScope.launch { repository.setThemeMode(themeMode) }
    }

    fun setStreamingEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setStreamingEnabled(enabled) }
    }
}
