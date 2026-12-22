package com.ayrashahid.android.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ayrashahid.android.core.di.AppContainer
import com.ayrashahid.android.data.local.ExecutionLogEntity
import com.ayrashahid.android.data.local.MemoryEntity
import com.ayrashahid.android.data.local.SkillConfigEntity
import com.ayrashahid.android.data.preferences.UserSettings
import com.ayrashahid.android.domain.model.GeminiModelInfo
import com.ayrashahid.android.domain.model.PersonaConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ApiConfigUiState(
    val maskedKey: String = "Not configured",
    val hasKey: Boolean = false,
    val isTesting: Boolean = false,
    val statusMessage: String = "",
    val isSuccess: Boolean? = null
)

class ApiConfigViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(ApiConfigUiState())
    val state: StateFlow<ApiConfigUiState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            val key = container.geminiProvider.authManager.getApiKey()
            _state.value = _state.value.copy(
                maskedKey = container.geminiProvider.authManager.buildMaskedPreview(key),
                hasKey = !key.isNullOrBlank()
            )
        }
    }

    fun saveKey(raw: String, onSaved: () -> Unit) {
        viewModelScope.launch {
            val res = container.geminiProvider.authManager.saveApiKey(raw)
            res.fold(
                onSuccess = {
                    refresh()
                    _state.value = _state.value.copy(statusMessage = "Encrypted & saved with Android Keystore.", isSuccess = true)
                    onSaved()
                },
                onFailure = { err ->
                    _state.value = _state.value.copy(statusMessage = err.message ?: "Save failed.", isSuccess = false)
                }
            )
        }
    }

    fun deleteKey(onDeleted: () -> Unit) {
        viewModelScope.launch {
            container.geminiProvider.authManager.deleteApiKey()
            container.geminiProvider.registry.resetVerification()
            refresh()
            _state.value = _state.value.copy(statusMessage = "API key removed from device.", isSuccess = null)
            onDeleted()
        }
    }

    fun testConnection() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isTesting = true, statusMessage = "Testing real Gemini API connectivity...", isSuccess = null)
            val report = container.geminiProvider.healthChecker.verifyKeyAndModels()
            _state.value = _state.value.copy(
                isTesting = false,
                statusMessage = "${report.summary} (Bidi Live verified: ${report.bidiCount})",
                isSuccess = report.ok
            )
        }
    }
}

class ModelManagerViewModel(private val container: AppContainer) : ViewModel() {
    val models: StateFlow<List<GeminiModelInfo>> = container.geminiProvider.registry.models
    val settings: StateFlow<UserSettings> = container.preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())
    val voices = container.geminiProvider.registry.voiceOptions

    private val _status = MutableStateFlow("Tap Verify All Models to run a real API compatibility check.")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun verifyAll() {
        viewModelScope.launch {
            _isBusy.value = true
            _status.value = "Querying /v1beta/models..."
            val report = container.geminiProvider.healthChecker.verifyKeyAndModels()
            _status.value = report.summary
            _isBusy.value = false
        }
    }

    fun selectModel(id: String) {
        viewModelScope.launch { container.preferences.setSelectedModel(id) }
    }

    fun selectVoice(voice: String) {
        viewModelScope.launch { container.preferences.setSelectedVoice(voice) }
    }
}

class PersonaStudioViewModel(private val container: AppContainer) : ViewModel() {
    val personas: StateFlow<List<PersonaConfig>> = container.personaRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val settings: StateFlow<UserSettings> = container.preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())
    val voices = container.geminiProvider.registry.voiceOptions

    fun selectPersona(id: String) {
        viewModelScope.launch { container.preferences.setSelectedPersona(id) }
    }

    fun savePersona(persona: PersonaConfig) {
        viewModelScope.launch { container.personaRepository.save(persona.copy(gender = "female")) }
    }

    fun duplicate(persona: PersonaConfig) {
        viewModelScope.launch { container.personaRepository.duplicate(persona) }
    }

    fun deleteCustom(id: String) {
        viewModelScope.launch { container.personaRepository.deleteCustom(id) }
    }
}

class MemoryCentreViewModel(private val container: AppContainer) : ViewModel() {
    val memories: StateFlow<List<MemoryEntity>> = container.memoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val settings: StateFlow<UserSettings> = container.preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    fun addMemory(category: String, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch { container.memoryRepository.addManual(category, content) }
    }

    fun updateMemory(entity: MemoryEntity, content: String, category: String) {
        if (content.isBlank()) return
        viewModelScope.launch { container.memoryRepository.update(entity, content, category) }
    }

    fun deleteMemory(entity: MemoryEntity) {
        viewModelScope.launch { container.memoryRepository.delete(entity) }
    }

    fun clearAll() {
        viewModelScope.launch { container.memoryRepository.clearAll() }
    }

    fun setAutoExtract(enabled: Boolean) {
        viewModelScope.launch { container.preferences.setAutoExtractMemory(enabled) }
    }
}

class SkillsCentreViewModel(private val container: AppContainer) : ViewModel() {
    val skills: StateFlow<List<SkillConfigEntity>> = container.skillRepository.observeSkills()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val logs: StateFlow<List<ExecutionLogEntity>> = container.skillRepository.observeLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleSkill(skillId: String, enabled: Boolean) {
        viewModelScope.launch {
            container.skillRepository.setEnabled(skillId, enabled)
            container.pythonBridge.setSkillEnabled(skillId, enabled)
        }
    }

    fun refreshFromPython() {
        viewModelScope.launch {
            container.pythonBridge.listSkills().getOrNull()?.skills?.let {
                container.skillRepository.syncFromPython(it)
            }
        }
    }

    fun clearLogs() {
        viewModelScope.launch { container.skillRepository.clearLogs() }
    }
}

class AyraViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(ApiConfigViewModel::class.java) -> ApiConfigViewModel(container) as T
        modelClass.isAssignableFrom(ModelManagerViewModel::class.java) -> ModelManagerViewModel(container) as T
        modelClass.isAssignableFrom(PersonaStudioViewModel::class.java) -> PersonaStudioViewModel(container) as T
        modelClass.isAssignableFrom(MemoryCentreViewModel::class.java) -> MemoryCentreViewModel(container) as T
        modelClass.isAssignableFrom(SkillsCentreViewModel::class.java) -> SkillsCentreViewModel(container) as T
        else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
