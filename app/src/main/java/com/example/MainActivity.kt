package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.data.local.LocalAuthRepository
import com.example.data.local.LocalAuthSession
import com.example.domain.HudMode
import com.example.domain.VoiceLanguageMode
import com.example.ui.UltronViewModel
import com.example.ui.components.MenuDestination
import com.example.ui.components.Ultron3dSplashOverlay
import com.example.ui.components.UltronMenuSheet
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.CerebroScreen
import com.example.ui.screens.CommandDeckScreen
import com.example.ui.screens.GateLoadingScreen
import com.example.ui.screens.GodModeScreen
import com.example.ui.screens.HomeConsoleScreen
import com.example.ui.screens.OfflineModelsScreen
import com.example.ui.screens.PhoneControlScreen
import com.example.ui.screens.SettingsHubScreen
import com.example.ui.screens.UltronSignInScreen
import com.example.ui.theme.UltronCrimson
import com.example.ui.theme.UltronFrost
import com.example.ui.theme.UltronSteel
import com.example.ui.theme.UltronSurface
import com.example.ui.theme.UltronSurfaceElevated
import com.example.ui.theme.UltronTheme
import com.example.ui.theme.UltronVoid
import kotlinx.coroutines.launch

const val ROUTE_HUD = "hud_console"
const val ROUTE_GOD_MODE = "god_mode"
const val ROUTE_CEREBRO = "cerebro_graph"
const val ROUTE_ARSENAL = "command_arsenal"
const val ROUTE_SETTINGS = "settings_hub"
const val ROUTE_APPEARANCE = "appearance_customize"
const val ROUTE_OFFLINE_MODELS = "offline_gguf_models"
const val ROUTE_PHONE_CONTROL = "phone_control_mode"

private data class UltronNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Firebase App Check for Firebase AI Logic (Gemini chat & TTS)
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(UltronVoid.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(UltronSurface.toArgb())
        )

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val localAuthRepo = remember(context) { LocalAuthRepository(context.applicationContext) }
            val session by localAuthRepo.sessionFlow.collectAsStateWithLifecycle(initialValue = LocalAuthSession.Loading)
            var showOpening3dSplash by rememberSaveable { mutableStateOf(true) }

            UltronTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    when (val current = session) {
                        LocalAuthSession.Loading -> GateLoadingScreen()
                        is LocalAuthSession.SignedOut -> UltronSignInScreen(
                            authRepository = localAuthRepo,
                            hasExistingAccounts = current.hasExistingAccounts
                        )
                        is LocalAuthSession.SignedIn -> {
                            val account = current.account
                            key(account.username) {
                                val ultronViewModel: UltronViewModel = viewModel(key = account.username)
                                val settings by ultronViewModel.settings.collectAsStateWithLifecycle()
                                val targetBrightness by ultronViewModel.windowBrightness.collectAsStateWithLifecycle()

                                LaunchedEffect(targetBrightness) {
                                    if (targetBrightness in 0.05f..1.0f) {
                                        val lp = window.attributes
                                        lp.screenBrightness = targetBrightness
                                        window.attributes = lp
                                    }
                                }

                                UltronTheme(appearance = settings.appearance) {
                                    UltronRootApp(
                                        viewModel = ultronViewModel,
                                        accountIdentity = "@${account.username} • ${account.email}",
                                        onSignOut = {
                                            scope.launch { localAuthRepo.signOut() }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (showOpening3dSplash) {
                        Ultron3dSplashOverlay(
                            onFinished = { showOpening3dSplash = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UltronRootApp(
    viewModel: UltronViewModel,
    accountIdentity: String,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HUD
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hudMode by viewModel.activeHudMode.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatAiState by viewModel.chatAiState.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.deepVocal.isSpeaking.collectAsStateWithLifecycle()
    val vocalAmplitude by viewModel.deepVocal.vocalAmplitude.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceRecognizer.isListening.collectAsStateWithLifecycle()
    val partialVoice by viewModel.voiceRecognizer.partialText.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val godModeCode by viewModel.godModeCode.collectAsStateWithLifecycle()
    val godModeLang by viewModel.godModeLanguage.collectAsStateWithLifecycle()
    val godModePrompt by viewModel.godModePrompt.collectAsStateWithLifecycle()
    val godModeImage by viewModel.godModeAttachment.collectAsStateWithLifecycle()
    val godModeAiState by viewModel.godModeAiState.collectAsStateWithLifecycle()
    val staticAuditReport by viewModel.staticAuditReport.collectAsStateWithLifecycle()
    val codeArtifacts by viewModel.codeArtifacts.collectAsStateWithLifecycle()

    val memoryNodes by viewModel.memoryNodes.collectAsStateWithLifecycle()
    val memoryEdges by viewModel.memoryEdges.collectAsStateWithLifecycle()
    val cerebroQuery by viewModel.cerebroQuery.collectAsStateWithLifecycle()
    val cerebroMatches by viewModel.cerebroMatches.collectAsStateWithLifecycle()

    val synthesizedTools by viewModel.synthesizedTools.collectAsStateWithLifecycle()
    val toolSynthState by viewModel.toolSynthState.collectAsStateWithLifecycle()
    val cyberScanState by viewModel.cyberScanState.collectAsStateWithLifecycle()

    val downloadedModels by viewModel.downloadedModels.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.modelDownloadProgress.collectAsStateWithLifecycle()
    val serverProbe by viewModel.localServerProbe.collectAsStateWithLifecycle()
    val isProbingServer by viewModel.isProbingServer.collectAsStateWithLifecycle()

    val isAccessibilityConnected by viewModel.isAccessibilityConnected.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val phoneActionLogs by viewModel.phoneActionLogs.collectAsStateWithLifecycle()
    val lastVoiceStatus by viewModel.lastVoiceStatus.collectAsStateWithLifecycle()

    var showMenuSheet by remember { mutableStateOf(false) }
    var showDocsDialog by remember { mutableStateOf(false) }

    val accentColor = Color(settings.appearance.primaryAccentHex)

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    val tabs = listOf(
        UltronNavTab(ROUTE_HUD, R.string.nav_hud, Icons.Filled.Radar, Icons.Outlined.Radar, "nav_hud"),
        UltronNavTab(ROUTE_GOD_MODE, R.string.nav_god_mode, Icons.Filled.Bolt, Icons.Outlined.Bolt, "nav_god_mode"),
        UltronNavTab(ROUTE_CEREBRO, R.string.nav_cerebro, Icons.Filled.Hub, Icons.Outlined.Hub, "nav_cerebro"),
        UltronNavTab(ROUTE_ARSENAL, R.string.nav_arsenal, Icons.Filled.Build, Icons.Outlined.Build, "nav_arsenal")
    )

    val showBottomBar = currentRoute in tabs.map { it.route }

    Scaffold(
        containerColor = UltronVoid,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = UltronSurface,
                    contentColor = UltronFrost
                ) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val indicatorTint = if (tab.route == ROUTE_GOD_MODE && settings.godModeEnabled) {
                            UltronCrimson
                        } else {
                            accentColor
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = indicatorTint,
                                selectedTextColor = indicatorTint,
                                unselectedIconColor = UltronSteel,
                                unselectedTextColor = UltronSteel,
                                indicatorColor = UltronSurfaceElevated
                            ),
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HUD
                ) {
                    composable(ROUTE_HUD) {
                        HomeConsoleScreen(
                            hudMode = hudMode,
                            settings = settings,
                            downloadedGgufCount = downloadedModels.size,
                            isAccessibilityConnected = isAccessibilityConnected,
                            telemetry = telemetry,
                            messages = messages,
                            chatAiState = chatAiState,
                            isSpeaking = isSpeaking,
                            isListening = isListening,
                            partialVoiceText = partialVoice,
                            vocalAmplitude = vocalAmplitude,
                            onOpenMenu = { showMenuSheet = true },
                            onOpenOfflineModels = { navController.navigate(ROUTE_OFFLINE_MODELS) },
                            onOpenAppearance = { navController.navigate(ROUTE_APPEARANCE) },
                            onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                            onOpenPhoneControl = { navController.navigate(ROUTE_PHONE_CONTROL) },
                            onToggleFullPhoneControl = viewModel::setFullPhoneControlEnabled,
                            onCycleHudMode = {
                                val all = HudMode.entries
                                val next = all[(all.indexOf(hudMode) + 1) % all.size]
                                viewModel.setHudMode(next)
                            },
                            onSelectPreset = viewModel::activateWorkspacePreset,
                            onSendCommand = viewModel::sendCommand,
                            onToggleListening = {
                                if (isListening) {
                                    viewModel.voiceRecognizer.stopListening()
                                } else {
                                    val langTag = when (settings.voiceLanguageMode) {
                                        VoiceLanguageMode.HINDI -> "hi-IN"
                                        VoiceLanguageMode.ENGLISH -> "en-US"
                                        VoiceLanguageMode.AUTO -> "en-IN"
                                    }
                                    viewModel.voiceRecognizer.startListening(
                                        languageTag = langTag,
                                        onFinalResult = { spoken -> viewModel.sendCommand(spoken) },
                                        onError = { err -> viewModel.showBanner(err) }
                                    )
                                }
                            },
                            onStopSpeaking = { viewModel.deepVocal.stopSpeaking() },
                            onCopyCode = { code ->
                                viewModel.systemServices.copyToClipboard("Ultron Code", code)
                                viewModel.showBanner("Code copied to clipboard, Boss.")
                            },
                            onOpenInGodMode = { code, lang ->
                                viewModel.loadCodeIntoGodMode(code, lang)
                                navigateTopTab(ROUTE_GOD_MODE)
                            },
                            onClearChat = viewModel::clearChatHistory,
                            onPermissionDenied = viewModel::showBanner
                        )
                    }

                    composable(ROUTE_GOD_MODE) {
                        GodModeScreen(
                            godModeEnabled = settings.godModeEnabled,
                            code = godModeCode,
                            language = godModeLang,
                            prompt = godModePrompt,
                            attachedImage = godModeImage,
                            aiState = godModeAiState,
                            staticAuditReport = staticAuditReport,
                            codeArtifacts = codeArtifacts,
                            onToggleGodMode = viewModel::toggleGodMode,
                            onCodeChange = viewModel::updateGodModeCode,
                            onLanguageChange = viewModel::updateGodModeLanguage,
                            onPromptChange = viewModel::updateGodModePrompt,
                            onAttachImage = viewModel::attachGodModeImage,
                            onExecutePreset = viewModel::executeGodModeTask,
                            onRunStaticAudit = viewModel::runLocalStaticAudit,
                            onSaveArtifact = viewModel::saveCurrentCodeArtifact,
                            onLoadArtifact = { artifact ->
                                viewModel.loadCodeIntoGodMode(artifact.code, artifact.language)
                                viewModel.showBanner("Loaded '${artifact.title}' into God Mode workspace.")
                            },
                            onDeleteArtifact = viewModel::deleteCodeArtifact,
                            onCopyCode = { code ->
                                viewModel.systemServices.copyToClipboard("God Mode Code", code)
                                viewModel.showBanner("Workspace code copied to clipboard.")
                            },
                            onShareCode = { title, code ->
                                viewModel.systemServices.shareText(title, code)
                            }
                        )
                    }

                    composable(ROUTE_CEREBRO) {
                        CerebroScreen(
                            nodes = memoryNodes,
                            edges = memoryEdges,
                            query = cerebroQuery,
                            matches = cerebroMatches,
                            onQueryChange = viewModel::updateCerebroQuery,
                            onAddNode = viewModel::addMemoryNode,
                            onDeleteNode = viewModel::deleteMemoryNode
                        )
                    }

                    composable(ROUTE_ARSENAL) {
                        CommandDeckScreen(
                            telemetry = telemetry,
                            settings = settings,
                            synthesizedTools = synthesizedTools,
                            toolSynthState = toolSynthState,
                            cyberScanState = cyberScanState,
                            hasProximitySensor = viewModel.minoritySensors.hasProximitySensor,
                            hasAccelerometer = viewModel.minoritySensors.hasAccelerometer,
                            isElevenLabsKeyConfigured = viewModel.isElevenLabsKeyConfigured,
                            elevenLabsKeyDiagnostic = viewModel.elevenLabsKeyDiagnostic,
                            lastVoiceStatus = lastVoiceStatus,
                            onSynthesizeTool = viewModel::synthesizePrometheusTool,
                            onRunSynthesizedTool = { tool, arg ->
                                viewModel.executeSynthesizedTool(tool, arg)
                                navigateTopTab(ROUTE_HUD)
                            },
                            onDeleteTool = viewModel::deleteSynthesizedTool,
                            onRunCyberAudit = viewModel::runCyberAudit,
                            onDispatchIotScene = viewModel::dispatchIotScene,
                            onSaveIotConfig = viewModel::saveHomeAssistantConfig,
                            onToggleVoiceWarp = viewModel::setVoiceWarpEnabled,
                            onWarpIntensityChange = viewModel::setVoiceWarpIntensity,
                            onSetVoiceLanguageMode = viewModel::setVoiceLanguageMode,
                            onSetVoiceToneProfile = viewModel::setVoiceToneProfile,
                            onSetVoiceEngineProvider = viewModel::setVoiceEngineProvider,
                            onSetGeminiVoiceActor = viewModel::setGeminiVoiceActor,
                            onTestVoiceSample = viewModel::testVoiceSample,
                            onToggleAutoSpeak = viewModel::setAutoSpeak,
                            onPlaySoundEffect = viewModel.deepVocal::playEffect,
                            onToggleMinoritySensors = viewModel::setMinorityArmed,
                            onToggleTorch = {
                                viewModel.systemServices.toggleFlashlight()
                                    .onSuccess { on ->
                                        viewModel.showBanner(if (on) "Flashlight engaged." else "Flashlight disengaged.")
                                    }
                                    .onFailure { err ->
                                        viewModel.showBanner(err.message ?: "Flashlight unavailable.")
                                    }
                            },
                            onInspectClipboard = {
                                val clip = viewModel.systemServices.readClipboard()
                                if (clip.isBlank()) {
                                    viewModel.showBanner("Clipboard is empty, Boss.")
                                } else {
                                    viewModel.sendCommand("Analyze and improve this clipboard content:\n$clip")
                                    navigateTopTab(ROUTE_HUD)
                                }
                            },
                            onSetFocusTimer = {
                                val ok = viewModel.systemServices.setSystemTimer(25 * 60, "Ultron Focus Sprint")
                                if (!ok) {
                                    viewModel.showBanner("No native Clock app handler found for timer intent.")
                                }
                            }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsHubScreen(
                            settings = settings,
                            downloadedModelCount = downloadedModels.size,
                            isElevenLabsKeyConfigured = viewModel.isElevenLabsKeyConfigured,
                            elevenLabsKeyDiagnostic = viewModel.elevenLabsKeyDiagnostic,
                            lastVoiceStatus = lastVoiceStatus,
                            isAdmin = false,
                            onOpenAdminPanel = {},
                            onOpenOfflineModels = { navController.navigate(ROUTE_OFFLINE_MODELS) },
                            onOpenAppearance = { navController.navigate(ROUTE_APPEARANCE) },
                            onSetIntelligenceProvider = viewModel::setIntelligenceProvider,
                            onToggleVoiceWarp = viewModel::setVoiceWarpEnabled,
                            onWarpIntensityChange = viewModel::setVoiceWarpIntensity,
                            onSetVoiceLanguageMode = viewModel::setVoiceLanguageMode,
                            onSetVoiceToneProfile = viewModel::setVoiceToneProfile,
                            onSetVoiceEngineProvider = viewModel::setVoiceEngineProvider,
                            onSetGeminiVoiceActor = viewModel::setGeminiVoiceActor,
                            onSetVoiceStylePrompt = viewModel::setVoiceStylePrompt,
                            onSetElevenLabsVoiceId = viewModel::setElevenLabsVoiceId,
                            onTestVoiceSample = viewModel::testVoiceSample,
                            onToggleAutoSpeak = viewModel::setAutoSpeak,
                            onToggleMinoritySensors = viewModel::setMinorityArmed,
                            onOpenPhoneControl = { navController.navigate(ROUTE_PHONE_CONTROL) },
                            onToggleTopBarTelemetry = viewModel::setShowTelemetryInTopBar,
                            onClearChat = viewModel::clearChatHistory,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_APPEARANCE) {
                        AppearanceScreen(
                            config = settings.appearance,
                            onUpdateConfig = viewModel::updateAppearance,
                            onResetDefaults = viewModel::resetAppearanceDefaults,
                            onDone = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_OFFLINE_MODELS) {
                        OfflineModelsScreen(
                            settings = settings,
                            catalog = viewModel.offlineModels.catalog,
                            downloadedModels = downloadedModels,
                            downloadProgress = downloadProgress,
                            serverProbe = serverProbe,
                            isProbingServer = isProbingServer,
                            onDownloadSpec = viewModel::downloadOpenSourceModel,
                            onDownloadCustomUrl = viewModel::downloadCustomGgufUrl,
                            onCancelDownload = viewModel::cancelActiveDownload,
                            onImportLocalUri = viewModel::importLocalGgufUri,
                            onDeleteModel = viewModel::deleteDownloadedModel,
                            onSetProvider = viewModel::setIntelligenceProvider,
                            onSaveServerConfig = viewModel::updateLocalLlmConfig,
                            onProbeServer = viewModel::probeLocalLlmServer,
                            onCopyRunCommand = { cmd ->
                                viewModel.systemServices.copyToClipboard("llama-server", cmd)
                                viewModel.showBanner("Copied llama-server launch command to clipboard.")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_PHONE_CONTROL) {
                        PhoneControlScreen(
                            settings = settings,
                            isAccessibilityConnected = isAccessibilityConnected,
                            installedApps = installedApps,
                            actionLogs = phoneActionLogs,
                            onToggleFullControl = viewModel::setFullPhoneControlEnabled,
                            onOpenAccessibilitySettings = viewModel::openAndroidAccessibilitySettings,
                            onRefreshApps = viewModel::refreshInstalledApps,
                            onQuickAction = viewModel::executeQuickPhoneAction,
                            onClearLogs = viewModel::clearPhoneActionLogs,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    if (showMenuSheet) {
        UltronMenuSheet(
            accentColor = accentColor,
            isAdmin = false,
            userEmail = accountIdentity,
            activeAccessCode = "",
            spokenRepliesEnabled = settings.autoSpeakReplies,
            onToggleSpokenReplies = viewModel::setAutoSpeak,
            onNavigate = { dest ->
                showMenuSheet = false
                when (dest) {
                    MenuDestination.CHAT -> navigateTopTab(ROUTE_HUD)
                    MenuDestination.MEMORY -> navigateTopTab(ROUTE_CEREBRO)
                    MenuDestination.SKILLS,
                    MenuDestination.ACTIVITIES,
                    MenuDestination.TASKS,
                    MenuDestination.PC_TV -> navigateTopTab(ROUTE_ARSENAL)
                    MenuDestination.PHONE_CONTROLS -> navController.navigate(ROUTE_PHONE_CONTROL)
                    MenuDestination.ARTIFACTS -> navigateTopTab(ROUTE_GOD_MODE)
                    MenuDestination.APPEARANCE -> navController.navigate(ROUTE_APPEARANCE)
                    MenuDestination.SETTINGS -> navController.navigate(ROUTE_SETTINGS)
                    MenuDestination.OFFLINE_MODELS -> navController.navigate(ROUTE_OFFLINE_MODELS)
                    MenuDestination.ADMIN_PANEL -> Unit
                    MenuDestination.SIGN_OUT -> onSignOut()
                    MenuDestination.EDIT_TOP_BAR -> {
                        val toggled = !settings.showTelemetryInTopBar
                        viewModel.setShowTelemetryInTopBar(toggled)
                        viewModel.showBanner(if (toggled) "Top bar telemetry enabled." else "Top bar telemetry hidden.")
                    }
                    MenuDestination.IDEAS,
                    MenuDestination.DOCS -> showDocsDialog = true
                }
            },
            onDismiss = { showMenuSheet = false }
        )
    }

    if (showDocsDialog) {
        AlertDialog(
            onDismissRequest = { showDocsDialog = false },
            containerColor = UltronSurfaceElevated,
            title = { Text("How to Command ULTRON", color = UltronFrost) },
            text = {
                Column {
                    Text("• Voice & Hinglish: \"Ultron, coding god mode on karo\", \"Remember my API port is 8080\".", color = UltronFrost)
                    Spacer(Modifier.height(6.dp))
                    Text("• Live Theme Control: \"Make the screen amber\", \"Switch to Cyber HUD\".", color = UltronFrost)
                    Spacer(Modifier.height(6.dp))
                    Text("• Offline Open-Source AI: Download Qwen3 / Llama 3.2 GGUF models in Settings -> GGUF & Offline AI and pair with local llama-server or Ollama.", color = UltronSteel)
                }
            },
            confirmButton = {
                TextButton(onClick = { showDocsDialog = false }) {
                    Text("Got it, Boss", color = accentColor)
                }
            }
        )
    }
}
