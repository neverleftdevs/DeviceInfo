package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.atlas.AtlasConfigSnapshot
import com.example.data.atlas.AtlasConnectionState
import com.example.data.atlas.AtlasDeviceContextBuilder
import com.example.data.atlas.AtlasGenerationResult
import com.example.data.atlas.AtlasKeyStore
import com.example.data.atlas.AtlasKeyValidationResult
import com.example.data.atlas.AtlasMessage
import com.example.data.atlas.AtlasModelOption
import com.example.data.atlas.AtlasRole
import com.example.data.atlas.GeminiApiClient
import com.example.model.DeviceDiagnosticsSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class AtlasViewModel(
    private val keyStore: AtlasKeyStore,
    private val apiClient: GeminiApiClient = GeminiApiClient()
) : ViewModel() {

    val config: StateFlow<AtlasConfigSnapshot> = keyStore.configFlow

    private val _messages = MutableStateFlow<List<AtlasMessage>>(emptyList())
    val messages: StateFlow<List<AtlasMessage>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _isValidatingKey = MutableStateFlow(false)
    val isValidatingKey: StateFlow<Boolean> = _isValidatingKey.asStateFlow()

    private val _validationFeedback = MutableStateFlow<String?>(null)
    val validationFeedback: StateFlow<String?> = _validationFeedback.asStateFlow()

    private val _validationSucceeded = MutableStateFlow<Boolean?>(null)
    val validationSucceeded: StateFlow<Boolean?> = _validationSucceeded.asStateFlow()

    private var activeGenerationJob: Job? = null
    private var activeValidationJob: Job? = null

    fun saveApiKey(rawKey: String, verifyImmediately: Boolean = true) {
        val trimmed = rawKey.trim()
        if (!AtlasKeyStore.isValidKeyFormat(trimmed)) {
            _validationSucceeded.value = false
            _validationFeedback.value = "Please enter a valid Gemini API key (16+ characters, no spaces)."
            return
        }
        val saved = keyStore.saveApiKey(trimmed)
        if (!saved) {
            _validationSucceeded.value = false
            _validationFeedback.value = "Could not securely encrypt and save the key on this device."
            return
        }
        _validationSucceeded.value = true
        _validationFeedback.value = if (verifyImmediately) {
            "Key saved securely. Verifying with Gemini…"
        } else {
            "Gemini API key encrypted and saved locally."
        }
        if (verifyImmediately) {
            testSavedKey()
        }
    }

    fun testSavedKey() {
        val savedKey = keyStore.getApiKey()
        if (savedKey.isNullOrBlank()) {
            _validationSucceeded.value = false
            _validationFeedback.value = "No Gemini API key saved yet."
            return
        }
        runKeyValidation(savedKey, persistState = true)
    }

    fun testCandidateKey(rawKey: String) {
        val trimmed = rawKey.trim()
        if (!AtlasKeyStore.isValidKeyFormat(trimmed)) {
            _validationSucceeded.value = false
            _validationFeedback.value = "Please enter a valid Gemini API key (16+ characters, no spaces)."
            return
        }
        runKeyValidation(trimmed, persistState = false)
    }

    private fun runKeyValidation(apiKey: String, persistState: Boolean) {
        activeValidationJob?.cancel()
        activeValidationJob = viewModelScope.launch {
            _isValidatingKey.value = true
            if (persistState) keyStore.setConnectionState(AtlasConnectionState.TESTING)
            val model = config.value.selectedModel
            val result = apiClient.validateApiKey(apiKey, model)
            _isValidatingKey.value = false
            when (result) {
                is AtlasKeyValidationResult.Valid -> {
                    if (persistState) keyStore.setConnectionState(AtlasConnectionState.VALID)
                    _validationSucceeded.value = true
                    _validationFeedback.value = "Connected to ${result.modelDisplayName} successfully."
                }
                is AtlasKeyValidationResult.Invalid -> {
                    if (persistState) keyStore.setConnectionState(AtlasConnectionState.INVALID)
                    _validationSucceeded.value = false
                    _validationFeedback.value = result.message
                }
            }
        }
    }

    fun clearValidationFeedback() {
        _validationFeedback.value = null
        _validationSucceeded.value = null
    }

    fun clearApiKey() {
        activeValidationJob?.cancel()
        activeGenerationJob?.cancel()
        _isGenerating.value = false
        _isValidatingKey.value = false
        keyStore.clearApiKey()
        _validationSucceeded.value = null
        _validationFeedback.value = "Gemini API key removed from device."
    }

    fun selectModel(model: AtlasModelOption) {
        keyStore.setSelectedModel(model)
    }

    fun setIncludeDeviceContext(enabled: Boolean) {
        keyStore.setIncludeDeviceContext(enabled)
    }

    fun setIncludeAccessStatus(enabled: Boolean) {
        keyStore.setIncludeAccessStatus(enabled)
    }

    fun sendMessage(
        prompt: String,
        snapshot: DeviceDiagnosticsSnapshot?,
        appVersion: String
    ) {
        val cleanedPrompt = prompt.trim()
        if (cleanedPrompt.isEmpty() || _isGenerating.value) return

        val apiKey = keyStore.getApiKey()
        if (apiKey.isNullOrBlank()) {
            _messages.update { current ->
                current + AtlasMessage(
                    id = nextId(),
                    role = AtlasRole.ASSISTANT,
                    text = "Add your Gemini API key in ATLAS settings to start asking questions.",
                    isError = true
                )
            }
            return
        }

        val currentConfig = config.value
        val attachContext = currentConfig.includeDeviceContext && snapshot != null
        val userMessage = AtlasMessage(
            id = nextId(),
            role = AtlasRole.USER,
            text = cleanedPrompt,
            includedDeviceContext = attachContext
        )

        val nextHistory = _messages.value + userMessage
        _messages.value = nextHistory
        launchGeneration(
            apiKey = apiKey,
            model = currentConfig.selectedModel,
            historyForApi = nextHistory,
            snapshot = snapshot,
            includeDeviceContext = currentConfig.includeDeviceContext,
            includeAccessStatus = currentConfig.includeAccessStatus,
            appVersion = appVersion
        )
    }

    fun retryLastMessage(
        snapshot: DeviceDiagnosticsSnapshot?,
        appVersion: String
    ) {
        if (_isGenerating.value) return
        val apiKey = keyStore.getApiKey()
        if (apiKey.isNullOrBlank()) return

        val currentList = _messages.value
        val withoutTrailingErrors = currentList.dropLastWhile { it.isError }
        if (withoutTrailingErrors.none { it.role == AtlasRole.USER }) return

        _messages.value = withoutTrailingErrors
        val currentConfig = config.value
        launchGeneration(
            apiKey = apiKey,
            model = currentConfig.selectedModel,
            historyForApi = withoutTrailingErrors,
            snapshot = snapshot,
            includeDeviceContext = currentConfig.includeDeviceContext,
            includeAccessStatus = currentConfig.includeAccessStatus,
            appVersion = appVersion
        )
    }

    fun cancelGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _isGenerating.value = false
    }

    fun clearConversation() {
        cancelGeneration()
        _messages.value = emptyList()
    }

    private fun launchGeneration(
        apiKey: String,
        model: AtlasModelOption,
        historyForApi: List<AtlasMessage>,
        snapshot: DeviceDiagnosticsSnapshot?,
        includeDeviceContext: Boolean,
        includeAccessStatus: Boolean,
        appVersion: String
    ) {
        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            _isGenerating.value = true
            try {
                val systemInstruction = withContext(Dispatchers.Default) {
                    AtlasDeviceContextBuilder.buildSystemInstruction(
                        snapshot = snapshot,
                        includeDeviceContext = includeDeviceContext,
                        includeAccessStatus = includeAccessStatus,
                        appVersion = appVersion
                    )
                }
                val result = apiClient.generateReply(
                    apiKey = apiKey,
                    model = model,
                    systemInstruction = systemInstruction,
                    history = historyForApi
                )
                when (result) {
                    is AtlasGenerationResult.Success -> {
                        keyStore.setConnectionState(AtlasConnectionState.VALID)
                        _messages.update { current ->
                            current + AtlasMessage(
                                id = nextId(),
                                role = AtlasRole.ASSISTANT,
                                text = result.text,
                                modelLabel = result.modelLabel,
                                includedDeviceContext = includeDeviceContext && snapshot != null
                            )
                        }
                    }
                    is AtlasGenerationResult.Error -> {
                        _messages.update { current ->
                            current + AtlasMessage(
                                id = nextId(),
                                role = AtlasRole.ASSISTANT,
                                text = result.message,
                                modelLabel = model.shortLabel,
                                isError = true
                            )
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Throwable) {
                _messages.update { current ->
                    current + AtlasMessage(
                        id = nextId(),
                        role = AtlasRole.ASSISTANT,
                        text = e.message?.replace(apiKey, "[REDACTED]")
                            ?: "Something went wrong while contacting Gemini.",
                        modelLabel = model.shortLabel,
                        isError = true
                    )
                }
            } finally {
                _isGenerating.value = false
            }
        }
    }

    private fun nextId(): String = UUID.randomUUID().toString()

    companion object {
        fun factory(
            keyStore: AtlasKeyStore,
            apiClient: GeminiApiClient = GeminiApiClient()
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AtlasViewModel(keyStore = keyStore, apiClient = apiClient) as T
            }
        }
    }
}
