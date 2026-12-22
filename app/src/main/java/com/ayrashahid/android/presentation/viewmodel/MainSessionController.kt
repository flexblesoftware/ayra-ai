package com.ayrashahid.android.presentation.viewmodel

import android.content.Context
import com.ayrashahid.android.core.di.AppContainer
import com.ayrashahid.android.core.service.AyraVoiceForegroundService
import com.ayrashahid.android.data.local.MessageEntity
import com.ayrashahid.android.domain.model.GeminiProtocol
import com.ayrashahid.android.domain.model.GeminiSessionEvent
import com.ayrashahid.android.domain.model.NativeActionRequestDto
import com.ayrashahid.android.domain.model.OrbState
import com.ayrashahid.android.domain.model.PersonaConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.UUID

data class SessionUiState(
    val conversationId: String = "default_session",
    val orbState: OrbState = OrbState.DISCONNECTED,
    val statusBanner: String = "Initializing AYRA...",
    val activePersona: PersonaConfig? = null,
    val activeModelId: String = "gemini-3.8-live",
    val activeVoice: String = "Aoede",
    val hasApiKey: Boolean = false,
    val isLiveSessionActive: Boolean = false,
    val isGenerating: Boolean = false,
    val agentActivity: String = "",
    val pendingConfirmation: NativeActionRequestDto? = null,
    val lastError: String? = null
)

class MainSessionController(
    private val appContext: Context,
    private val container: AppContainer
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    val messages: StateFlow<List<MessageEntity>> =
        container.conversationRepository.observeMessages("default_session")
            .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orbAmplitude: StateFlow<Float> = combine(
        container.geminiProvider.audioStreamManager.inputAmplitude,
        container.geminiProvider.audioStreamManager.outputAmplitude,
        _uiState
    ) { inAmp, outAmp, s ->
        when (s.orbState) {
            OrbState.LISTENING -> inAmp
            OrbState.SPEAKING -> outAmp
            else -> 0f
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), 0f)

    private var streamingAssistantBuffer = StringBuilder()
    private var streamingAssistantMsgId: String? = null
    private var activeToolCallId: String? = null
    private var activeToolCallName: String? = null

    init {
        observeGeminiLiveEvents()
        initializeEnvironment()
    }

    fun initializeEnvironment() {
        scope.launch {
            _uiState.value = _uiState.value.copy(orbState = OrbState.CONNECTING, statusBanner = "Starting Python AI Brain...")
            container.personaRepository.seedBuiltInsIfNeeded()
            val settings = container.preferences.settingsFlow.first()
            val persona = container.personaRepository.getById(settings.selectedPersonaId)
            val hasKey = container.geminiProvider.authManager.hasApiKey()

            val health = container.pythonBridge.healthCheck()
            val skillsRes = container.pythonBridge.listSkills()
            skillsRes.getOrNull()?.skills?.let { container.skillRepository.syncFromPython(it) }

            val statusText = health.fold(
                onSuccess = { h -> "Python ${h.pythonVersion} ready (${h.skillsRegistered} skills)" },
                onFailure = { err -> "Python init warning: ${err.message}" }
            )

            container.conversationRepository.ensureConversation("default_session", "AYRA Session", persona.id)
            _uiState.value = _uiState.value.copy(
                orbState = if (hasKey) OrbState.IDLE else OrbState.DISCONNECTED,
                statusBanner = if (hasKey) statusText else "$statusText · Add API Key in Settings",
                activePersona = persona,
                activeModelId = settings.selectedModelId,
                activeVoice = settings.selectedVoice,
                hasApiKey = hasKey,
                lastError = health.exceptionOrNull()?.message
            )
        }
    }

    fun refreshPreferences() {
        scope.launch {
            val settings = container.preferences.settingsFlow.first()
            val persona = container.personaRepository.getById(settings.selectedPersonaId)
            val hasKey = container.geminiProvider.authManager.hasApiKey()
            _uiState.value = _uiState.value.copy(
                activePersona = persona,
                activeModelId = settings.selectedModelId,
                activeVoice = settings.selectedVoice,
                hasApiKey = hasKey,
                orbState = if (!_uiState.value.isLiveSessionActive) {
                    if (hasKey) OrbState.IDLE else OrbState.DISCONNECTED
                } else _uiState.value.orbState
            )
        }
    }

    fun toggleVoiceSession() {
        if (_uiState.value.isLiveSessionActive) {
            stopLiveSession()
        } else {
            startLiveSession()
        }
    }

    fun startLiveSession() {
        scope.launch {
            refreshPreferences()
            val settings = container.preferences.settingsFlow.first()
            val persona = container.personaRepository.getById(settings.selectedPersonaId)
            val memories = container.memoryRepository.getAllAsDtos()
            val skills = container.skillRepository.getEnabledMap()

            _uiState.value = _uiState.value.copy(
                orbState = OrbState.CONNECTING,
                statusBanner = "Preparing AYRA Python context...",
                lastError = null
            )

            val contextObj = container.pythonBridge.buildLiveContext(
                query = "live session start",
                persona = persona,
                memories = memories,
                enabledSkills = skills
            ).getOrNull()

            val sysInstruction = contextObj?.get("system_instruction")?.jsonPrimitive?.content.orEmpty()
            val funcDecls: JsonArray? = contextObj?.get("function_declarations")?.jsonArray

            val startRes = container.geminiProvider.sessionManager.startLiveSession(
                modelId = settings.selectedModelId,
                voiceName = settings.selectedVoice,
                systemInstruction = sysInstruction,
                functionDeclarations = funcDecls,
                resumptionHandle = settings.lastResumptionHandle.takeIf { it.isNotBlank() }
            )

            startRes.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    orbState = OrbState.ERROR,
                    statusBanner = err.message ?: "Unable to connect to Gemini Live.",
                    lastError = err.message,
                    isLiveSessionActive = false
                )
            }
        }
    }

    fun stopLiveSession() {
        container.geminiProvider.audioStreamManager.stopCapture()
        container.geminiProvider.audioStreamManager.interruptPlayback()
        container.geminiProvider.sessionManager.stopLiveSession("User ended session")
        AyraVoiceForegroundService.stop(appContext)
        _uiState.value = _uiState.value.copy(
            isLiveSessionActive = false,
            orbState = if (_uiState.value.hasApiKey) OrbState.IDLE else OrbState.DISCONNECTED,
            statusBanner = "Voice session stopped",
            agentActivity = ""
        )
    }

    fun interruptSpeaking() {
        container.geminiProvider.audioStreamManager.interruptPlayback()
        streamingAssistantBuffer.clear()
        streamingAssistantMsgId = null
        _uiState.value = _uiState.value.copy(
            isGenerating = false,
            orbState = if (_uiState.value.isLiveSessionActive) OrbState.LISTENING else OrbState.IDLE,
            agentActivity = "Interrupted by user"
        )
    }

    fun sendUserText(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        scope.launch {
            val settings = container.preferences.settingsFlow.first()
            val persona = container.personaRepository.getById(settings.selectedPersonaId)
            val memories = container.memoryRepository.getAllAsDtos()
            val enabledSkills = container.skillRepository.getEnabledMap()
            val hasKey = container.geminiProvider.authManager.hasApiKey()

            container.conversationRepository.ensureConversation("default_session", text.take(40), persona.id)
            container.conversationRepository.appendMessage("default_session", "user", text, isVoice = false)

            _uiState.value = _uiState.value.copy(
                orbState = OrbState.THINKING,
                isGenerating = true,
                agentActivity = "Python Brain analyzing intent & offline memory...",
                lastError = null
            )

            val taskRes = container.pythonBridge.processTask(
                text = text,
                persona = persona,
                memories = memories,
                enabledSkills = enabledSkills,
                hasApiKey = hasKey,
                autoExtractMemory = settings.autoExtractMemory
            )

            val task = taskRes.getOrElse { err ->
                val msg = "Python engine error: ${err.message}"
                container.conversationRepository.appendMessage("default_session", "assistant", msg, status = "error")
                _uiState.value = _uiState.value.copy(orbState = OrbState.ERROR, isGenerating = false, lastError = msg)
                return@launch
            }

            if (task.extractedMemories.isNotEmpty() && settings.autoExtractMemory) {
                container.memoryRepository.saveDtos(task.extractedMemories)
            }

            // Native Android actions queued by Python orchestrator
            if (task.nativeActions.isNotEmpty()) {
                val first = task.nativeActions.first()
                if (first.requiresConfirmation) {
                    _uiState.value = _uiState.value.copy(
                        orbState = OrbState.PROCESSING,
                        pendingConfirmation = first,
                        agentActivity = "Waiting for user confirmation: ${first.skillId}",
                        isGenerating = false
                    )
                    return@launch
                } else {
                    executeNativeAction(first)
                    return@launch
                }
            }

            // Pure local Python result (calculator, date/time, memory ops)
            if (task.replyHint.isNotBlank() && !task.requiresLlm) {
                container.conversationRepository.appendMessage("default_session", "assistant", task.replyHint)
                _uiState.value = _uiState.value.copy(
                    orbState = if (_uiState.value.isLiveSessionActive) OrbState.LISTENING else OrbState.IDLE,
                    isGenerating = false,
                    agentActivity = task.progress.lastOrNull().orEmpty()
                )
                return@launch
            }

            // If Gemini Live WebSocket is already active, stream through Live session
            if (container.geminiProvider.sessionManager.isLiveConnected()) {
                container.geminiProvider.sessionManager.sendLiveText(text)
                _uiState.value = _uiState.value.copy(
                    orbState = OrbState.THINKING,
                    agentActivity = "Sent to Gemini Live (${settings.selectedModelId})"
                )
                return@launch
            }

            // Otherwise route to REST generateContent adapter honestly
            if (!hasKey) {
                val offlineMsg = "I'm ready offline for memory, alarms, apps, time, and math — add your Gemini API key in Settings to enable cloud AI replies."
                container.conversationRepository.appendMessage("default_session", "assistant", offlineMsg)
                _uiState.value = _uiState.value.copy(
                    orbState = OrbState.DISCONNECTED,
                    isGenerating = false,
                    agentActivity = "Offline local mode"
                )
                return@launch
            }

            val modelInfo = container.geminiProvider.registry.getModel(settings.selectedModelId)
            val restResult = container.geminiProvider.sessionManager.sendRestTurn(
                modelId = settings.selectedModelId,
                systemInstruction = task.systemInstruction,
                text = text
            )
            restResult.fold(
                onSuccess = { reply ->
                    container.conversationRepository.appendMessage("default_session", "assistant", reply)
                    _uiState.value = _uiState.value.copy(
                        orbState = OrbState.IDLE,
                        isGenerating = false,
                        agentActivity = if (modelInfo?.protocol == GeminiProtocol.BIDI_GENERATE_CONTENT.name) {
                            "Replied via REST fallback (tap Orb for Live voice)"
                        } else {
                            "Replied via REST (${settings.selectedModelId})"
                        }
                    )
                },
                onFailure = { err ->
                    val safe = err.message ?: "Request failed."
                    container.conversationRepository.appendMessage("default_session", "assistant", "API error: $safe", status = "error")
                    _uiState.value = _uiState.value.copy(
                        orbState = OrbState.ERROR,
                        isGenerating = false,
                        lastError = safe,
                        agentActivity = "Error"
                    )
                }
            )
        }
    }

    fun confirmPendingAction() {
        val action = _uiState.value.pendingConfirmation ?: return
        _uiState.value = _uiState.value.copy(pendingConfirmation = null)
        scope.launch { executeNativeAction(action) }
    }

    fun dismissPendingAction() {
        val action = _uiState.value.pendingConfirmation ?: return
        _uiState.value = _uiState.value.copy(pendingConfirmation = null, orbState = OrbState.IDLE)
        scope.launch {
            container.pythonBridge.cancelTask(action.taskId)
            container.conversationRepository.appendMessage("default_session", "assistant", "Okay, I cancelled that action.")
            if (activeToolCallId != null && activeToolCallName != null) {
                container.geminiProvider.sessionManager.sendToolResponse(
                    activeToolCallId!!,
                    activeToolCallName!!,
                    buildJsonObject { put("ok", false); put("cancelled", true) }
                )
                activeToolCallId = null
                activeToolCallName = null
            }
        }
    }

    private suspend fun executeNativeAction(action: NativeActionRequestDto) {
        _uiState.value = _uiState.value.copy(orbState = OrbState.PROCESSING, agentActivity = "Running ${action.skillId}...")
        val res = container.skillCoordinator.executeAuthorizedAction(action)
        val prefix = if (res.success) "" else "Failed: "
        container.conversationRepository.appendMessage("default_session", "assistant", "$prefix${res.message}")

        if (activeToolCallId != null && activeToolCallName != null) {
            container.geminiProvider.sessionManager.sendToolResponse(
                activeToolCallId!!,
                activeToolCallName!!,
                buildJsonObject {
                    put("ok", res.success)
                    put("message", res.message)
                }
            )
            activeToolCallId = null
            activeToolCallName = null
        }

        _uiState.value = _uiState.value.copy(
            orbState = if (_uiState.value.isLiveSessionActive) OrbState.LISTENING else OrbState.IDLE,
            isGenerating = false,
            agentActivity = if (res.success) "Verified: ${action.skillId}" else "Action failed"
        )
    }

    private fun observeGeminiLiveEvents() {
        scope.launch {
            container.geminiProvider.sessionManager.liveEvents.collect { event ->
                when (event) {
                    is GeminiSessionEvent.Connecting -> {
                        _uiState.value = _uiState.value.copy(orbState = OrbState.CONNECTING, statusBanner = "Connecting Gemini Live...")
                    }
                    is GeminiSessionEvent.Connected -> {
                        _uiState.value = _uiState.value.copy(statusBanner = "Connected — awaiting setupComplete")
                    }
                    is GeminiSessionEvent.SetupComplete -> {
                        AyraVoiceForegroundService.start(appContext, "Listening live (${_uiState.value.activeModelId})")
                        val cap = container.geminiProvider.audioStreamManager.startCapture { pcm ->
                            container.geminiProvider.sessionManager.sendAudioChunk(pcm)
                        }
                        if (cap.isSuccess) {
                            _uiState.value = _uiState.value.copy(
                                isLiveSessionActive = true,
                                orbState = OrbState.LISTENING,
                                statusBanner = "Live voice active"
                            )
                        } else {
                            _uiState.value = _uiState.value.copy(
                                isLiveSessionActive = true,
                                orbState = OrbState.IDLE,
                                statusBanner = "Connected (text-only — ${cap.exceptionOrNull()?.message})"
                            )
                        }
                    }
                    is GeminiSessionEvent.AudioChunk -> {
                        if (_uiState.value.orbState != OrbState.SPEAKING) {
                            _uiState.value = _uiState.value.copy(orbState = OrbState.SPEAKING)
                        }
                        container.geminiProvider.audioStreamManager.playPcm24kHz(event.pcm24kHz, event.rmsAmplitude)
                    }
                    is GeminiSessionEvent.TextDelta -> {
                        if (event.isUserTranscript) {
                            container.conversationRepository.appendMessage("default_session", "user", event.text, isVoice = true)
                        } else {
                            streamingAssistantBuffer.append(event.text)
                            val id = streamingAssistantMsgId ?: UUID.randomUUID().toString().also { streamingAssistantMsgId = it }
                            container.conversationRepository.updateMessage(
                                MessageEntity(id, "default_session", "assistant", streamingAssistantBuffer.toString(), System.currentTimeMillis(), isVoice = true)
                            )
                        }
                    }
                    is GeminiSessionEvent.ToolCallRequested -> {
                        activeToolCallId = event.callId
                        activeToolCallName = event.name
                        _uiState.value = _uiState.value.copy(orbState = OrbState.PROCESSING, agentActivity = "Routing tool call '${event.name}' via Python...")
                        val routed = container.pythonBridge.routeToolCall(event.name, event.argsJson).getOrNull()
                        if (routed == null || !routed.allowed) {
                            container.geminiProvider.sessionManager.sendToolResponse(
                                event.callId,
                                event.name,
                                buildJsonObject { put("ok", false); put("error", routed?.error ?: "Blocked by safety gate.") }
                            )
                            activeToolCallId = null
                            activeToolCallName = null
                        } else if (!routed.isNative) {
                            container.geminiProvider.sessionManager.sendToolResponse(
                                event.callId,
                                event.name,
                                routed.result ?: JsonObject(emptyMap())
                            )
                            activeToolCallId = null
                            activeToolCallName = null
                        } else if (routed.nativeAction != null) {
                            if (routed.nativeAction.requiresConfirmation) {
                                _uiState.value = _uiState.value.copy(pendingConfirmation = routed.nativeAction)
                            } else {
                                executeNativeAction(routed.nativeAction)
                            }
                        }
                    }
                    is GeminiSessionEvent.ToolCallCancelled -> {
                        activeToolCallId = null
                        activeToolCallName = null
                    }
                    is GeminiSessionEvent.Interrupted -> {
                        interruptSpeaking()
                    }
                    is GeminiSessionEvent.TurnComplete -> {
                        streamingAssistantBuffer.clear()
                        streamingAssistantMsgId = null
                        container.geminiProvider.audioStreamManager.markTurnPlaybackComplete()
                        _uiState.value = _uiState.value.copy(
                            isGenerating = false,
                            orbState = if (_uiState.value.isLiveSessionActive) OrbState.LISTENING else OrbState.IDLE
                        )
                    }
                    is GeminiSessionEvent.ResumptionToken -> {
                        container.preferences.saveResumptionHandle(event.handle)
                    }
                    is GeminiSessionEvent.GoAway -> {
                        _uiState.value = _uiState.value.copy(statusBanner = "Session expiring (${event.timeLeft}) — reconnect ready")
                    }
                    is GeminiSessionEvent.Error -> {
                        _uiState.value = _uiState.value.copy(
                            orbState = OrbState.ERROR,
                            statusBanner = event.message,
                            lastError = event.message,
                            isGenerating = false
                        )
                    }
                    is GeminiSessionEvent.Closed -> {
                        container.geminiProvider.audioStreamManager.stopCapture()
                        AyraVoiceForegroundService.stop(appContext)
                        _uiState.value = _uiState.value.copy(
                            isLiveSessionActive = false,
                            orbState = if (_uiState.value.hasApiKey) OrbState.IDLE else OrbState.DISCONNECTED,
                            statusBanner = event.reason
                        )
                    }
                }
            }
        }
    }

    fun release() {
        container.geminiProvider.audioStreamManager.releaseAll()
        container.geminiProvider.sessionManager.stopLiveSession("App disposed")
        AyraVoiceForegroundService.stop(appContext)
    }
}
