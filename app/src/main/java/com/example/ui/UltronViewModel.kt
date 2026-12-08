package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DeepVocalEngine
import com.example.core.LocalServerProbeResult
import com.example.core.MinoritySensorManager
import com.example.core.OfflineModelsManager
import com.example.core.PhoneCommandFastParser
import com.example.core.PhoneControllerEngine
import com.example.core.PhoneSystemServices
import com.example.core.SoundEffect
import com.example.core.SpatialGestureEvent
import com.example.core.UltronAccessibilityService
import com.example.core.VoiceCommandRecognizer
import com.example.data.ai.GodModeCodeOutput
import com.example.data.ai.UltronAiRepository
import com.example.data.local.CerebroDatabase
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CodeArtifactEntity
import com.example.data.local.MemoryEdgeEntity
import com.example.data.local.MemoryNodeEntity
import com.example.data.local.SynthesizedToolEntity
import com.example.data.local.UltronPreferences
import com.example.data.local.UltronSettings
import com.example.data.remote.GlobalAiConfig
import com.example.domain.AppearanceConfig
import com.example.domain.CerebroMatch
import com.example.domain.CerebroVectorEngine
import com.example.domain.CodeLanguage
import com.example.domain.CyberAuditResult
import com.example.domain.DownloadedGgufModel
import com.example.domain.GeminiVoiceActor
import com.example.domain.GodModePreset
import com.example.domain.HudMode
import com.example.domain.HudStylePreset
import com.example.domain.InstalledAppEntry
import com.example.domain.IntelligenceProvider
import com.example.domain.ModelDownloadProgress
import com.example.domain.OpenSourceModelSpec
import com.example.domain.PhoneActionLog
import com.example.domain.PhoneActionPlan
import com.example.domain.PhoneActionType
import com.example.domain.PhoneTelemetry
import com.example.domain.PlannedPhoneAction
import com.example.domain.VoiceEngineProvider
import com.example.domain.VoiceLanguageMode
import com.example.domain.VoiceToneProfile
import com.example.domain.WorkspacePreset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "UltronViewModel"

sealed interface ChatAiState {
    data object Idle : ChatAiState
    data object Loading : ChatAiState
    data class Streaming(val text: String) : ChatAiState
    data class Error(val message: String) : ChatAiState
}

sealed interface GodModeAiState {
    data object Idle : GodModeAiState
    data object Loading : GodModeAiState
    data class Success(val output: GodModeCodeOutput) : GodModeAiState
    data class Error(val message: String) : GodModeAiState
}

sealed interface ToolSynthState {
    data object Idle : ToolSynthState
    data object Loading : ToolSynthState
    data class Success(val tool: SynthesizedToolEntity) : ToolSynthState
    data class Error(val message: String) : ToolSynthState
}

sealed interface CyberScanState {
    data object Idle : CyberScanState
    data object Scanning : CyberScanState
    data class Result(val audit: CyberAuditResult) : CyberScanState
    data class Error(val message: String) : CyberScanState
}

class UltronViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = CerebroDatabase.getInstance(application).cerebroDao()
    private val prefs = UltronPreferences(application)
    private val aiRepo = UltronAiRepository()
    val systemServices = PhoneSystemServices(application)
    val phoneController = PhoneControllerEngine(application, systemServices)
    val deepVocal = DeepVocalEngine(application, viewModelScope)
    val minoritySensors = MinoritySensorManager(application)
    val voiceRecognizer = VoiceCommandRecognizer(application)
    val offlineModels = OfflineModelsManager(application)

    val settings: StateFlow<UltronSettings> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UltronSettings()
    )

    val memoryNodes: StateFlow<List<MemoryNodeEntity>> = dao.observeNodes().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val memoryEdges: StateFlow<List<MemoryEdgeEntity>> = dao.observeEdges().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val synthesizedTools: StateFlow<List<SynthesizedToolEntity>> = dao.observeTools().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val codeArtifacts: StateFlow<List<CodeArtifactEntity>> = dao.observeCodeArtifacts().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val chatMessages: StateFlow<List<ChatMessageEntity>> = dao.observeMessages().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val downloadedModels: StateFlow<List<DownloadedGgufModel>> = offlineModels.downloadedModels
    val modelDownloadProgress: StateFlow<ModelDownloadProgress?> = offlineModels.downloadProgress

    private val _localServerProbe = MutableStateFlow<LocalServerProbeResult?>(null)
    val localServerProbe: StateFlow<LocalServerProbeResult?> = _localServerProbe.asStateFlow()

    private val _isProbingServer = MutableStateFlow(false)
    val isProbingServer: StateFlow<Boolean> = _isProbingServer.asStateFlow()

    private var activeDownloadJob: Job? = null

    private val _activeHudMode = MutableStateFlow(HudMode.COGNITION)
    val activeHudMode: StateFlow<HudMode> = _activeHudMode.asStateFlow()

    private val _chatAiState = MutableStateFlow<ChatAiState>(ChatAiState.Idle)
    val chatAiState: StateFlow<ChatAiState> = _chatAiState.asStateFlow()

    private val _telemetry = MutableStateFlow(systemServices.collectTelemetry())
    val telemetry: StateFlow<PhoneTelemetry> = _telemetry.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _windowBrightness = MutableStateFlow(-1f)
    val windowBrightness: StateFlow<Float> = _windowBrightness.asStateFlow()

    // Coding God Mode state
    private val _godModeCode = MutableStateFlow(
        "// Welcome to Ultron Coding God Mode, Boss.\n// Paste code, pick a preset, or attach a bug screenshot.\n"
    )
    val godModeCode: StateFlow<String> = _godModeCode.asStateFlow()

    private val _godModeLanguage = MutableStateFlow(CodeLanguage.KOTLIN)
    val godModeLanguage: StateFlow<CodeLanguage> = _godModeLanguage.asStateFlow()

    private val _godModePrompt = MutableStateFlow("")
    val godModePrompt: StateFlow<String> = _godModePrompt.asStateFlow()

    private val _godModeAttachment = MutableStateFlow<Bitmap?>(null)
    val godModeAttachment: StateFlow<Bitmap?> = _godModeAttachment.asStateFlow()

    private val _godModeAiState = MutableStateFlow<GodModeAiState>(GodModeAiState.Idle)
    val godModeAiState: StateFlow<GodModeAiState> = _godModeAiState.asStateFlow()

    private val _staticAuditReport = MutableStateFlow<String?>(null)
    val staticAuditReport: StateFlow<String?> = _staticAuditReport.asStateFlow()

    // Cerebro Search state
    private val _cerebroQuery = MutableStateFlow("")
    val cerebroQuery: StateFlow<String> = _cerebroQuery.asStateFlow()

    private val _cerebroMatches = MutableStateFlow<List<CerebroMatch>>(emptyList())
    val cerebroMatches: StateFlow<List<CerebroMatch>> = _cerebroMatches.asStateFlow()

    // Prometheus Tool Synthesis & Cyber Audit state
    private val _toolSynthState = MutableStateFlow<ToolSynthState>(ToolSynthState.Idle)
    val toolSynthState: StateFlow<ToolSynthState> = _toolSynthState.asStateFlow()

    private val _cyberScanState = MutableStateFlow<CyberScanState>(CyberScanState.Idle)
    val cyberScanState: StateFlow<CyberScanState> = _cyberScanState.asStateFlow()

    // Full Phone Control Mode state
    val isAccessibilityConnected: StateFlow<Boolean> = UltronAccessibilityService.isConnected

    private val _installedApps = MutableStateFlow<List<InstalledAppEntry>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppEntry>> = _installedApps.asStateFlow()

    private val _phoneActionLogs = MutableStateFlow<List<PhoneActionLog>>(emptyList())
    val phoneActionLogs: StateFlow<List<PhoneActionLog>> = _phoneActionLogs.asStateFlow()

    private val _remoteAiConfig = MutableStateFlow(GlobalAiConfig())
    val remoteAiConfig: StateFlow<GlobalAiConfig> = _remoteAiConfig.asStateFlow()

    private val _isAdminUser = MutableStateFlow(false)
    val isAdminUser: StateFlow<Boolean> = _isAdminUser.asStateFlow()

    private var lastShownWelcomeBanner: String = ""

    init {
        refreshInstalledApps()
        viewModelScope.launch {
            settings.collect { s ->
                syncVocalSettings(s, _remoteAiConfig.value)
                minoritySensors.setArmed(s.minorityGestureEnabled)
                if (s.godModeEnabled && _activeHudMode.value == HudMode.COGNITION) {
                    _activeHudMode.value = HudMode.CODE
                }
            }
        }

        viewModelScope.launch {
            deepVocal.voiceStatusNotice.collect { notice ->
                showBanner(notice)
            }
        }

        viewModelScope.launch {
            while (isActive) {
                _telemetry.value = systemServices.collectTelemetry()
                delay(10_000L)
            }
        }

        viewModelScope.launch {
            minoritySensors.gestureEvents.collect { event ->
                when (event) {
                    SpatialGestureEvent.PALM_WAKE_WAVE -> {
                        systemServices.triggerHapticPulse(heavy = false)
                        deepVocal.playEffect(SoundEffect.SONAR_PING)
                        _activeHudMode.value = HudMode.GHOST
                        showBanner("Project Minority: Palm wave detected — Ultron listening, Boss.")
                    }
                    SpatialGestureEvent.TACTICAL_SHAKE_LOCK -> {
                        systemServices.triggerHapticPulse(heavy = true)
                        deepVocal.stopSpeaking()
                        activateWorkspacePreset(WorkspacePreset.STEALTH_BLACKOUT)
                        showBanner("Project Minority: Shake gesture triggered Stealth Lockdown.")
                    }
                }
            }
        }
    }

    fun showBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun updateRemoteGovernance(config: GlobalAiConfig, isAdmin: Boolean) {
        _remoteAiConfig.value = config
        _isAdminUser.value = isAdmin
        syncVocalSettings(settings.value, config)

        if (!isAdmin && !config.allowPhoneControl && settings.value.fullPhoneControlEnabled) {
            viewModelScope.launch { prefs.setFullPhoneControlEnabled(false) }
        }
        val banner = config.welcomeBanner.trim()
        if (banner.isNotBlank() && banner != lastShownWelcomeBanner) {
            lastShownWelcomeBanner = banner
            showBanner(banner)
        }
    }

    private fun syncVocalSettings(s: UltronSettings, remote: GlobalAiConfig) {
        val forcedEngine = VoiceEngineProvider.entries.firstOrNull {
            it.id == remote.forceVoiceEngine
        }
        val effectiveEngine = if (remote.forceVoiceEngine != "AUTO" && forcedEngine != null) {
            forcedEngine
        } else {
            s.voiceEngineProvider
        }
        val remoteActor = GeminiVoiceActor.entries.firstOrNull {
            it.voiceName.equals(remote.defaultGeminiVoice, ignoreCase = true)
        }
        val effectiveActor = if (remote.forceVoiceEngine != "AUTO" && remoteActor != null) {
            remoteActor
        } else {
            s.geminiVoiceActor
        }
        val effectivePrompt = remote.voiceStyleDirective.trim().ifBlank { s.voiceStylePrompt }

        deepVocal.updateWarpSettings(
            enabled = s.voiceWarpEnabled,
            intensity = s.voiceWarpIntensity,
            langMode = s.voiceLanguageMode,
            tone = s.voiceToneProfile,
            engineProvider = effectiveEngine,
            geminiActor = effectiveActor,
            stylePrompt = effectivePrompt,
            voiceId = s.elevenLabsVoiceId
        )
    }

    fun setHudMode(mode: HudMode) {
        _activeHudMode.value = mode
        systemServices.triggerHapticPulse(heavy = false)
    }

    fun toggleGodMode(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setGodModeEnabled(enabled)
            _activeHudMode.value = if (enabled) HudMode.CODE else HudMode.COGNITION
            if (enabled) {
                deepVocal.playEffect(SoundEffect.REPULSOR_CHARGE)
                showBanner("Coding God Mode Overdrive engaged, Boss.")
            } else {
                showBanner("Returned to Neural Core standard mode.")
            }
        }
    }

    fun activateWorkspacePreset(preset: WorkspacePreset) {
        viewModelScope.launch {
            prefs.setActiveWorkspacePreset(preset.id)
            _activeHudMode.value = preset.hudMode
            _windowBrightness.value = preset.targetBrightness
            val isGod = preset == WorkspacePreset.CODING_GOD
            prefs.setGodModeEnabled(isGod)

            when (preset) {
                WorkspacePreset.CYBER_AUDIT -> deepVocal.playEffect(SoundEffect.RED_ALERT_SIREN)
                WorkspacePreset.CODING_GOD -> deepVocal.playEffect(SoundEffect.REPULSOR_CHARGE)
                else -> deepVocal.playEffect(SoundEffect.SYSTEM_BOOT)
            }

            val currentSettings = settings.value
            if (currentSettings.homeAssistantUrl.isNotBlank() && currentSettings.homeAssistantToken.isNotBlank()) {
                val res = systemServices.triggerHomeAssistantScene(
                    currentSettings.homeAssistantUrl,
                    currentSettings.homeAssistantToken,
                    preset.iotPreset
                )
                res.onSuccess { showBanner("${preset.title} active • IoT synced") }
                    .onFailure { showBanner("${preset.title} active • IoT: ${it.message}") }
            } else {
                showBanner("${preset.title} engaged, Boss.")
            }
        }
    }

    fun sendCommand(rawInput: String) {
        val command = rawInput.trim()
        if (command.isBlank()) return

        val remote = _remoteAiConfig.value
        val isAdmin = _isAdminUser.value
        if (!isAdmin && !remote.aiEnabled) {
            _chatAiState.value = ChatAiState.Error(
                remote.maintenanceMessage.ifBlank { "Ultron AI is temporarily paused by Admin." }
            )
            showBanner(remote.maintenanceMessage.ifBlank { "AI paused by Admin." })
            return
        }

        viewModelScope.launch {
            detectAndApplyIntentTriggers(command)

            dao.insertMessage(
                ChatMessageEntity(
                    role = "user",
                    text = command,
                    hudMode = _activeHudMode.value.code
                )
            )

            handleAutoMemoryCapture(command)

            val allNodes = dao.getAllNodesOnce()
            val allEdges = dao.getAllEdgesOnce()
            val matches = CerebroVectorEngine.search(command, allNodes, allEdges, topK = 4)
            val cerebroContext = if (matches.isNotEmpty()) {
                matches.joinToString("\n") { m ->
                    val neighborNote = if (m.connectedNeighbors.isNotEmpty()) {
                        " [Linked: ${m.connectedNeighbors.joinToString { "${it.first}->${it.second.title}" }}]"
                    } else ""
                    "- (${String.format("%.2f", m.score)}) ${m.node.title} [${m.node.category}]: ${m.node.content}$neighborNote"
                }
            } else {
                ""
            }

            val t = systemServices.collectTelemetry()
            _telemetry.value = t
            val telemetrySummary = "Battery ${t.batteryPercent}% (${if (t.isCharging) "Charging" else "Discharging"}, ${t.batteryTempC}°C), " +
                "RAM ${t.ramUsedMb}/${t.ramTotalMb}MB, Net ${t.networkType} (${t.localIpAddress}), Session ${t.activeSessionMinutes}m"

            val recentHistory = dao.getRecentMessagesOnce(10)
                .reversed()
                .dropLast(1)
                .filter { it.role == "user" || it.role == "model" }
                .map { it.role to it.text }

            _chatAiState.value = ChatAiState.Loading
            val currentSettings = settings.value

            // Autonomous Full Phone Control interception when enabled & permitted by Admin
            var executedPhoneContext = ""
            if (currentSettings.fullPhoneControlEnabled && (isAdmin || remote.allowPhoneControl)) {
                val plan: PhoneActionPlan? = try {
                    PhoneCommandFastParser.tryFastParse(command) ?: run {
                        if (currentSettings.intelligenceProvider == IntelligenceProvider.AUTO_CLOUD) {
                            val appNames = _installedApps.value.map { it.appName }
                            val screenCtx = UltronAccessibilityService.instance?.captureScreenContext().orEmpty()
                            aiRepo.planPhoneControlActions(
                                userCommand = command,
                                installedAppsSample = appNames,
                                screenContext = screenCtx
                            )
                        } else null
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Phone action planner skipped: ${e.message}")
                    null
                }

                if (plan != null && plan.actions.any { it.type != PhoneActionType.CHAT_ONLY }) {
                    val logs = phoneController.executePlan(plan.actions) { targetB ->
                        _windowBrightness.value = targetB
                    }
                    appendPhoneActionLogs(logs)
                    val summaryBlock = buildString {
                        appendLine(plan.summaryForBoss)
                        appendLine()
                        logs.filter { it.actionName != "CHAT" }.forEach { log ->
                            val badge = if (log.success) "[OK]" else "[SETUP NEEDED]"
                            appendLine("• $badge ${log.actionName}: ${log.detail}")
                        }
                    }.trim()

                    val anySuccess = logs.any { it.success }
                    if (anySuccess) {
                        systemServices.triggerHapticPulse(heavy = false)
                    }
                    showBanner(logs.lastOrNull()?.detail ?: plan.summaryForBoss)

                    if (!plan.shouldReplyInChat) {
                        dao.insertMessage(
                            ChatMessageEntity(
                                role = "model",
                                text = summaryBlock,
                                hudMode = _activeHudMode.value.code
                            )
                        )
                        _chatAiState.value = ChatAiState.Idle
                        if (currentSettings.autoSpeakReplies) {
                            deepVocal.speak(plan.summaryForBoss)
                        }
                        return@launch
                    } else {
                        executedPhoneContext = "[EXECUTED PHONE ACTIONS]\n$summaryBlock\n"
                    }
                }
            }

            try {
                val fullReply = if (currentSettings.intelligenceProvider == IntelligenceProvider.OFFLINE_LOCAL) {
                    offlineModels.streamLocalInference(
                        baseUrl = currentSettings.localLlmUrl,
                        modelName = currentSettings.localLlmModelName,
                        userPrompt = if (executedPhoneContext.isNotBlank()) "$executedPhoneContext\n$command" else command,
                        historyPairs = recentHistory,
                        cerebroContext = cerebroContext,
                        godMode = currentSettings.godModeEnabled,
                        hudMode = _activeHudMode.value,
                        onChunk = { partial ->
                            _chatAiState.value = ChatAiState.Streaming(partial)
                        }
                    )
                } else {
                    aiRepo.streamUltronReply(
                        userPrompt = if (executedPhoneContext.isNotBlank()) "$executedPhoneContext\n$command" else command,
                        historyPairs = recentHistory,
                        cerebroContext = cerebroContext,
                        telemetrySummary = telemetrySummary,
                        godMode = currentSettings.godModeEnabled && (isAdmin || remote.allowGodMode),
                        hudMode = _activeHudMode.value,
                        voiceLanguageMode = currentSettings.voiceLanguageMode,
                        remoteConfig = remote,
                        onChunk = { partial ->
                            _chatAiState.value = ChatAiState.Streaming(partial)
                        }
                    )
                }

                if (fullReply.isNotBlank()) {
                    val extracted = extractCodeBlock(fullReply)
                    dao.insertMessage(
                        ChatMessageEntity(
                            role = "model",
                            text = fullReply,
                            hudMode = _activeHudMode.value.code,
                            codeBlock = extracted?.first,
                            codeLanguage = extracted?.second
                        )
                    )
                    _chatAiState.value = ChatAiState.Idle
                    if (currentSettings.autoSpeakReplies) {
                        deepVocal.speak(fullReply)
                    }
                } else {
                    _chatAiState.value = ChatAiState.Error("Neural core returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Command timed out", e)
                _chatAiState.value = ChatAiState.Error("Neural link timed out after fallback. Check connectivity, Boss.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Command inference failed", e)
                _chatAiState.value = ChatAiState.Error(aiRepo.formatExceptionDetails(e))
            }
        }
    }

    private suspend fun detectAndApplyIntentTriggers(command: String) {
        val lower = command.lowercase()
        val currentAppearance = settings.value.appearance
        when {
            "make the screen amber" in lower || "amber theme" in lower -> {
                prefs.updateAppearance(currentAppearance.copy(primaryAccentHex = 0xFFFFB020))
                showBanner("HUD chroma shifted to Amber, Boss.")
            }
            "make the screen crimson" in lower || "red theme" in lower -> {
                prefs.updateAppearance(currentAppearance.copy(primaryAccentHex = 0xFFFF2A3B))
                showBanner("HUD chroma shifted to Crimson, Boss.")
            }
            "make the screen cyan" in lower -> {
                prefs.updateAppearance(currentAppearance.copy(primaryAccentHex = 0xFF00E5FF))
                showBanner("HUD chroma shifted to Cyan, Boss.")
            }
            "switch to cyber hud" in lower || "hud mode" in lower -> {
                prefs.updateAppearance(
                    currentAppearance.copy(
                        themePreset = HudStylePreset.TACTICAL_HUD,
                        useHudFont = true,
                        useHudCards = true
                    )
                )
            }
            "modern theme" in lower -> {
                prefs.updateAppearance(
                    currentAppearance.copy(
                        themePreset = HudStylePreset.MODERN,
                        useHudFont = false,
                        useHudCards = false
                    )
                )
            }
            "god mode" in lower || "coding ka man" in lower || "coding mode" in lower -> {
                prefs.setGodModeEnabled(true)
                _activeHudMode.value = HudMode.CODE
                _windowBrightness.value = WorkspacePreset.CODING_GOD.targetBrightness
            }
            "security scan" in lower || "cyber audit" in lower -> {
                _activeHudMode.value = HudMode.SENTRY
                runCyberAudit("127.0.0.1")
            }
            "chill mode" in lower || "movie dekhni" in lower -> {
                _activeHudMode.value = HudMode.SONIC
                _windowBrightness.value = WorkspacePreset.CINEMA_CHILL.targetBrightness
            }
            "padhai" in lower || "research" in lower -> {
                _activeHudMode.value = HudMode.SEARCH
            }
            "stealth" in lower || "lockdown" in lower -> {
                _activeHudMode.value = HudMode.PURGE
                _windowBrightness.value = WorkspacePreset.STEALTH_BLACKOUT.targetBrightness
            }
            "flashlight" in lower || "torch" in lower -> {
                val res = systemServices.toggleFlashlight()
                res.onSuccess { on ->
                    showBanner(if (on) "Optical torch engaged, Boss." else "Optical torch disengaged.")
                }
            }
            "full phone control on" in lower || "phone control on" in lower || "phone control chalu" in lower -> {
                setFullPhoneControlEnabled(true)
            }
            "full phone control off" in lower || "phone control off" in lower || "phone control band" in lower -> {
                setFullPhoneControlEnabled(false)
            }
        }
    }

    private suspend fun handleAutoMemoryCapture(command: String) {
        val lower = command.lowercase()
        val prefixes = listOf("remember that ", "remember ", "yaad rakhna ", "save to cerebro ")
        val matchedPrefix = prefixes.firstOrNull { lower.startsWith(it) } ?: return
        val content = command.substring(matchedPrefix.length).trim()
        if (content.length < 4) return

        val title = content.split(Regex("\\s+")).take(5).joinToString(" ")
        addMemoryNode(title = title, content = content, category = "FACT", importance = 4)
    }

    private fun extractCodeBlock(markdown: String): Pair<String, String>? {
        val regex = Regex("```([a-zA-Z0-9_+-]*)\\n([\\s\\S]*?)```")
        val match = regex.find(markdown) ?: return null
        val lang = match.groupValues[1].ifBlank { "code" }
        val code = match.groupValues[2].trim()
        return if (code.isNotBlank()) code to lang else null
    }

    // --- Offline Open-Source GGUF Models & Local LLM ---

    fun downloadOpenSourceModel(spec: OpenSourceModelSpec) {
        if (activeDownloadJob?.isActive == true) {
            showBanner("A model download is already active, Boss. Wait or cancel it first.")
            return
        }
        activeDownloadJob = viewModelScope.launch {
            val res = offlineModels.downloadModel(spec)
            res.onSuccess { parsed ->
                deepVocal.playEffect(SoundEffect.SYSTEM_BOOT)
                showBanner("${spec.name} downloaded & verified (${if (parsed.isValidGguf) "GGUF v${parsed.ggufVersion}" else "saved"}). Ready for local runtime.")
            }.onFailure { err ->
                showBanner("Download error: ${err.message}")
            }
        }
    }

    fun downloadCustomGgufUrl(fileName: String, url: String) {
        if (url.isBlank()) return
        if (activeDownloadJob?.isActive == true) {
            showBanner("A model download is already active, Boss.")
            return
        }
        val cleanFileName = fileName.ifBlank {
            url.substringAfterLast('/').substringBefore('?').ifBlank { "custom_model.gguf" }
        }
        activeDownloadJob = viewModelScope.launch {
            val res = offlineModels.downloadCustomGguf(
                id = "custom_${System.currentTimeMillis()}",
                displayName = cleanFileName,
                fileName = cleanFileName,
                url = url
            )
            res.onSuccess {
                deepVocal.playEffect(SoundEffect.SYSTEM_BOOT)
                showBanner("Custom GGUF '${it.fileName}' downloaded, Boss.")
            }.onFailure {
                showBanner("Custom download failed: ${it.message}")
            }
        }
    }

    fun cancelActiveDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        showBanner("Model download cancelled.")
    }

    fun importLocalGgufUri(uri: Uri) {
        viewModelScope.launch {
            val res = offlineModels.importLocalGguf(uri)
            res.onSuccess { model ->
                showBanner("Imported ${model.fileName} (${if (model.isValidGguf) "GGUF v${model.ggufVersion}, ${model.tensorCount} tensors" else "binary saved"}). ")
            }.onFailure { err ->
                showBanner("Import failed: ${err.message}")
            }
        }
    }

    fun deleteDownloadedModel(fileName: String) {
        if (offlineModels.deleteModel(fileName)) {
            showBanner("Removed '$fileName' from offline vault.")
        }
    }

    fun setIntelligenceProvider(provider: IntelligenceProvider) {
        viewModelScope.launch {
            prefs.setIntelligenceProvider(provider)
            showBanner("Intelligence engine switched to ${provider.label}.")
        }
    }

    fun updateLocalLlmConfig(url: String, modelName: String) {
        viewModelScope.launch {
            prefs.setLocalLlmConfig(url, modelName)
            showBanner("Offline inference endpoint saved.")
        }
    }

    fun probeLocalLlmServer(url: String) {
        viewModelScope.launch {
            _isProbingServer.value = true
            val result = offlineModels.probeLocalServer(url)
            _localServerProbe.value = result
            _isProbingServer.value = false
            if (result.reachable && result.models.isNotEmpty()) {
                prefs.setLocalLlmConfig(result.endpoint, result.models.first())
            }
        }
    }

    // --- Appearance & Top Bar Customization ---

    fun updateAppearance(config: AppearanceConfig) {
        viewModelScope.launch {
            prefs.updateAppearance(config)
        }
    }

    fun resetAppearanceDefaults() {
        viewModelScope.launch {
            prefs.updateAppearance(AppearanceConfig())
            showBanner("Appearance restored to default HUD calibration.")
        }
    }

    fun setShowTelemetryInTopBar(show: Boolean) {
        viewModelScope.launch {
            prefs.setShowTelemetryInTopBar(show)
        }
    }

    // --- Coding God Mode Actions ---

    fun updateGodModeCode(code: String) {
        _godModeCode.value = code
    }

    fun updateGodModeLanguage(lang: CodeLanguage) {
        _godModeLanguage.value = lang
    }

    fun updateGodModePrompt(prompt: String) {
        _godModePrompt.value = prompt
    }

    fun attachGodModeImage(bitmap: Bitmap?) {
        _godModeAttachment.value = bitmap
        if (bitmap != null) {
            showBanner("Optical HUD screenshot attached for code analysis, Boss.")
        }
    }

    fun loadCodeIntoGodMode(code: String, languageHint: String? = null) {
        _godModeCode.value = code
        if (!languageHint.isNullOrBlank()) {
            CodeLanguage.entries.firstOrNull {
                it.label.equals(languageHint, ignoreCase = true) ||
                    it.extension.equals(languageHint, ignoreCase = true)
            }?.let { _godModeLanguage.value = it }
        }
        viewModelScope.launch { prefs.setGodModeEnabled(true) }
        _activeHudMode.value = HudMode.CODE
    }

    fun executeGodModeTask(preset: GodModePreset? = null) {
        val remote = _remoteAiConfig.value
        val isAdmin = _isAdminUser.value
        if (!isAdmin && !remote.aiEnabled) {
            _godModeAiState.value = GodModeAiState.Error(remote.maintenanceMessage.ifBlank { "AI paused by Admin." })
            return
        }
        if (!isAdmin && !remote.allowGodMode) {
            _godModeAiState.value = GodModeAiState.Error("Coding God Mode is disabled by Admin policy.")
            return
        }

        val basePrompt = _godModePrompt.value.trim()
        val instruction = when {
            preset != null && basePrompt.isNotBlank() -> "${preset.promptPrefix}$basePrompt"
            preset != null -> "${preset.promptPrefix}Analyze and improve the active workspace code."
            basePrompt.isNotBlank() -> basePrompt
            _godModeAttachment.value != null -> "Extract the code or error traceback from this screenshot, fix all bugs, and provide production code."
            else -> {
                _godModeAiState.value = GodModeAiState.Error("Enter a coding directive or pick a God Mode preset, Boss.")
                return
            }
        }

        viewModelScope.launch {
            prefs.setGodModeEnabled(true)
            _activeHudMode.value = HudMode.CODE
            _godModeAiState.value = GodModeAiState.Loading
            try {
                val result = aiRepo.runGodModeCodeTask(
                    instruction = instruction,
                    currentCode = _godModeCode.value,
                    targetLanguage = _godModeLanguage.value.label,
                    attachedImage = _godModeAttachment.value,
                    remoteConfig = remote
                )
                _godModeCode.value = result.code
                _godModeAiState.value = GodModeAiState.Success(result)
                deepVocal.playEffect(SoundEffect.REPULSOR_CHARGE)
                if (settings.value.autoSpeakReplies) {
                    deepVocal.speak(result.explanation)
                }
            } catch (e: TimeoutCancellationException) {
                _godModeAiState.value = GodModeAiState.Error("God Mode synthesis timed out. Try a smaller scope, Boss.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "God Mode failed", e)
                _godModeAiState.value = GodModeAiState.Error(e.localizedMessage ?: "God Mode synthesis failed.")
            }
        }
    }

    fun runLocalStaticAudit() {
        val code = _godModeCode.value
        if (code.isBlank()) {
            _staticAuditReport.value = "Workspace is empty, Boss."
            return
        }
        val lines = code.lines()
        val braceBalance = code.count { it == '{' } - code.count { it == '}' }
        val parenBalance = code.count { it == '(' } - code.count { it == ')' }
        val todos = lines.count { "TODO" in it || "FIXME" in it }
        val hardcodedSecrets = Regex("(api_key|secret|password|token)\\s*=\\s*\"[^\"]+\"", RegexOption.IGNORE_CASE)
            .findAll(code).count()
        val unsafeBang = Regex("!!").findAll(code).count()

        _staticAuditReport.value = buildString {
            appendLine("LINES: ${lines.size} • CHARS: ${code.length}")
            appendLine("BRACE DELTA: $braceBalance • PAREN DELTA: $parenBalance")
            appendLine("UNSAFE !! OPS: $unsafeBang • TODO/FIXME: $todos")
            append("POTENTIAL HARDCODED SECRETS: $hardcodedSecrets")
        }
    }

    fun saveCurrentCodeArtifact(titleInput: String) {
        val code = _godModeCode.value.trim()
        if (code.isBlank()) return
        val title = titleInput.ifBlank { "Ultron_${_godModeLanguage.value.label}_${System.currentTimeMillis() % 10000}" }
        viewModelScope.launch {
            dao.insertCodeArtifact(
                CodeArtifactEntity(
                    title = title,
                    language = _godModeLanguage.value.label,
                    code = code
                )
            )
            addMemoryNode(
                title = "Code: $title",
                content = "${_godModeLanguage.value.label} module saved in God Mode Vault (${code.lines().size} lines).",
                category = "CODE_SNIPPET",
                importance = 4
            )
            showBanner("Artifact '$title' archived in Code Vault & Cerebro.")
        }
    }

    fun deleteCodeArtifact(id: Long) {
        viewModelScope.launch { dao.deleteCodeArtifact(id) }
    }

    // --- Project Cerebro Actions ---

    fun updateCerebroQuery(query: String) {
        _cerebroQuery.value = query
        viewModelScope.launch {
            val nodes = dao.getAllNodesOnce()
            val edges = dao.getAllEdgesOnce()
            _cerebroMatches.value = if (query.isBlank()) {
                emptyList()
            } else {
                CerebroVectorEngine.search(query, nodes, edges, topK = 8)
            }
        }
    }

    fun addMemoryNode(
        title: String,
        content: String,
        category: String = "FACT",
        importance: Int = 3
    ) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            val existing = dao.getAllNodesOnce()
            val newId = dao.insertNode(
                MemoryNodeEntity(
                    title = title.trim(),
                    content = content.trim(),
                    category = category,
                    importance = importance.coerceIn(1, 5)
                )
            )
            val edges = dao.getAllEdgesOnce()
            val related = CerebroVectorEngine.search("$title $content", existing, edges, topK = 2)
            for (match in related) {
                if (match.score >= 0.14f) {
                    dao.insertEdge(
                        MemoryEdgeEntity(
                            sourceNodeId = newId,
                            targetNodeId = match.node.id,
                            relation = "RELATED_TO",
                            weight = match.score
                        )
                    )
                }
            }
            if (_cerebroQuery.value.isNotBlank()) {
                updateCerebroQuery(_cerebroQuery.value)
            }
            showBanner("Cerebro indexed '$title' into local knowledge graph.")
        }
    }

    fun deleteMemoryNode(id: Long) {
        viewModelScope.launch {
            dao.deleteEdgesForNode(id)
            dao.deleteNode(id)
            if (_cerebroQuery.value.isNotBlank()) {
                updateCerebroQuery(_cerebroQuery.value)
            }
        }
    }

    // --- Project Prometheus Actions ---

    fun synthesizePrometheusTool(goal: String) {
        if (goal.isBlank()) return
        viewModelScope.launch {
            _toolSynthState.value = ToolSynthState.Loading
            try {
                val draft = aiRepo.synthesizeTool(goal)
                val entity = SynthesizedToolEntity(
                    name = draft.name,
                    triggerPhrase = draft.triggerPhrase,
                    category = draft.category,
                    description = draft.description,
                    promptTemplate = draft.promptTemplate
                )
                val id = dao.insertTool(entity)
                val saved = entity.copy(id = id)
                _toolSynthState.value = ToolSynthState.Success(saved)
                deepVocal.playEffect(SoundEffect.SYSTEM_BOOT)
                showBanner("Project Prometheus hot-loaded '${saved.name}' into active registry.")
            } catch (e: TimeoutCancellationException) {
                _toolSynthState.value = ToolSynthState.Error("Tool synthesis timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _toolSynthState.value = ToolSynthState.Error(e.localizedMessage ?: "Synthesis failed.")
            }
        }
    }

    fun executeSynthesizedTool(tool: SynthesizedToolEntity, inputArg: String) {
        viewModelScope.launch {
            dao.incrementToolExecution(tool.id)
            val resolved = tool.promptTemplate.replace("{{input}}", inputArg.ifBlank { "current mobile context" })
            sendCommand("[PROMETHEUS TOOL: ${tool.name}] $resolved")
        }
    }

    fun deleteSynthesizedTool(id: Long) {
        viewModelScope.launch { dao.deleteTool(id) }
    }

    // --- Cyber Sentry & Genesis IoT & Deep-Vocal ---

    fun runCyberAudit(targetHost: String) {
        viewModelScope.launch {
            _activeHudMode.value = HudMode.SENTRY
            _cyberScanState.value = CyberScanState.Scanning
            try {
                val result = systemServices.runCyberAudit(targetHost)
                _cyberScanState.value = CyberScanState.Result(result)
                deepVocal.playEffect(SoundEffect.SONAR_PING)
            } catch (e: Exception) {
                _cyberScanState.value = CyberScanState.Error(e.localizedMessage ?: "Audit failed.")
            }
        }
    }

    fun dispatchIotScene(preset: String) {
        viewModelScope.launch {
            val s = settings.value
            val res = systemServices.triggerHomeAssistantScene(s.homeAssistantUrl, s.homeAssistantToken, preset)
            res.onSuccess { showBanner(it) }
                .onFailure { showBanner(it.message ?: "Home Assistant sync failed.") }
        }
    }

    fun saveHomeAssistantConfig(url: String, token: String) {
        viewModelScope.launch {
            prefs.setHomeAssistantConfig(url, token)
            showBanner("Home Assistant bridge credentials saved locally.")
        }
    }

    fun setVoiceWarpEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setVoiceWarpEnabled(enabled) }
    }

    fun setVoiceWarpIntensity(intensity: Float) {
        viewModelScope.launch { prefs.setVoiceWarpIntensity(intensity) }
    }

    fun setVoiceLanguageMode(mode: VoiceLanguageMode) {
        viewModelScope.launch {
            prefs.setVoiceLanguageMode(mode)
            showBanner("Voice language set to ${mode.label}.")
        }
    }

    fun setVoiceToneProfile(profile: VoiceToneProfile) {
        viewModelScope.launch {
            prefs.setVoiceToneProfile(profile)
            showBanner("Vocal tone switched to ${profile.label}.")
        }
    }

    val isElevenLabsKeyConfigured: Boolean
        get() = deepVocal.isElevenLabsKeyConfigured()

    val elevenLabsKeyDiagnostic: String
        get() = deepVocal.elevenLabsKeyDiagnostic()

    val lastVoiceStatus: StateFlow<String?> = deepVocal.lastVoiceStatus

    fun setVoiceEngineProvider(provider: VoiceEngineProvider) {
        viewModelScope.launch {
            prefs.setVoiceEngineProvider(provider)
            showBanner("Voice engine switched to ${provider.label}.")
        }
    }

    fun setGeminiVoiceActor(actor: GeminiVoiceActor) {
        viewModelScope.launch {
            prefs.setGeminiVoiceActor(actor)
            showBanner("Gemini voice set to ${actor.label}.")
        }
    }

    fun setVoiceStylePrompt(stylePrompt: String) {
        viewModelScope.launch {
            prefs.setVoiceStylePrompt(stylePrompt)
            showBanner("Gemini voice style direction updated.")
        }
    }

    fun setElevenLabsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setElevenLabsEnabled(enabled)
            showBanner(
                if (enabled) {
                    if (isElevenLabsKeyConfigured) {
                        "ElevenLabs Neural Voiceover ON (Voice: ${settings.value.elevenLabsVoiceId})."
                    } else {
                        elevenLabsKeyDiagnostic
                    }
                } else {
                    "Switched to Gemini Neural AI voice."
                }
            )
        }
    }

    fun setElevenLabsVoiceId(voiceId: String) {
        viewModelScope.launch {
            val clean = voiceId.trim().ifBlank { UltronPreferences.DEFAULT_ELEVENLABS_VOICE_ID }
            prefs.setElevenLabsVoiceId(clean)
            showBanner("ElevenLabs Voice ID set to $clean.")
        }
    }

    fun testVoiceSample(hindi: Boolean) {
        deepVocal.testVoiceSample(hindiSample = hindi)
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoSpeakReplies(enabled) }
    }

    fun setMinorityArmed(armed: Boolean) {
        viewModelScope.launch {
            prefs.setMinorityGestureEnabled(armed)
            if (armed) {
                _activeHudMode.value = HudMode.GHOST
                showBanner("Project Minority armed: wave over top sensor to wake, shake to lockdown.")
            } else {
                showBanner("Project Minority spatial sensors disarmed.")
            }
        }
    }

    // --- Full Phone Control Mode Actions ---

    fun setFullPhoneControlEnabled(enabled: Boolean) {
        if (enabled && !_isAdminUser.value && !_remoteAiConfig.value.allowPhoneControl) {
            showBanner("Full Phone Control is disabled by Admin.")
            return
        }
        viewModelScope.launch {
            prefs.setFullPhoneControlEnabled(enabled)
            if (enabled) {
                refreshInstalledApps()
                deepVocal.playEffect(SoundEffect.REPULSOR_CHARGE)
                val a11yReady = phoneController.isAccessibilityBridgeActive()
                showBanner(
                    if (a11yReady) {
                        "Full Phone Control ON — Ultron commands your device, Boss."
                    } else {
                        "Full Phone Control ON. Enable Ultron Accessibility for touch & navigation."
                    }
                )
            } else {
                showBanner("Full Phone Control Mode disengaged.")
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = phoneController.getInstalledLauncherApps()
        }
    }

    fun executeQuickPhoneAction(type: PhoneActionType, target: String = "", intValue: Int = -1) {
        viewModelScope.launch {
            val logs = phoneController.executePlan(
                listOf(PlannedPhoneAction(type = type, target = target, intValue = intValue))
            ) { b -> _windowBrightness.value = b }
            appendPhoneActionLogs(logs)
            logs.lastOrNull()?.let { showBanner(it.detail) }
        }
    }

    fun openAndroidAccessibilitySettings() {
        if (!phoneController.openAccessibilitySettings()) {
            showBanner("Open Device Settings -> Accessibility -> Ultron AI Phone Control.")
        }
    }

    fun clearPhoneActionLogs() {
        _phoneActionLogs.value = emptyList()
    }

    private fun appendPhoneActionLogs(newLogs: List<PhoneActionLog>) {
        if (newLogs.isEmpty()) return
        _phoneActionLogs.value = (newLogs.reversed() + _phoneActionLogs.value).take(40)
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            dao.clearChatHistory()
            showBanner("HUD neural transcript purged.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        deepVocal.release()
        minoritySensors.setArmed(false)
        voiceRecognizer.stopListening()
    }
}
