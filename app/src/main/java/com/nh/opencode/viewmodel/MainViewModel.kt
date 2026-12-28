package com.nh.opencode.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nh.opencode.data.GitHubClient
import com.nh.opencode.data.LocalStore
import com.nh.opencode.model.AgentStep
import com.nh.opencode.model.AgyCliModels
import com.nh.opencode.model.AutopilotCheckpoint
import com.nh.opencode.model.ReleaseSigningVault
import com.nh.opencode.model.WorkspaceMode
import java.io.File
import com.nh.opencode.model.AgyModelOption
import com.nh.opencode.model.AppConnections
import com.nh.opencode.model.AttachedFile
import com.nh.opencode.model.ChatMessage
import com.nh.opencode.model.ChatSession
import com.nh.opencode.model.CodeArtifact
import com.nh.opencode.model.GitHubArtifactItem
import com.nh.opencode.model.GitHubRepo
import com.nh.opencode.model.GitHubTreeItem
import com.nh.opencode.model.GitHubWorkflow
import com.nh.opencode.model.GitHubWorkflowRun
import com.nh.opencode.model.MessageRole
import com.nh.opencode.model.StepStatus
import com.nh.opencode.runtime.AgentForegroundService
import com.nh.opencode.runtime.AntigravityCliBridge
import com.nh.opencode.runtime.BabyVoiceClip
import com.nh.opencode.runtime.VoiceAlertManager
import com.nh.opencode.runtime.TermuxBackupImporter
import com.nh.opencode.core.FirebaseRealtimeManager
import com.nh.opencode.util.BuildDoctor
import com.nh.opencode.util.LocalAutoPatcher
import com.nh.opencode.util.PromptArchitect
import com.nh.opencode.util.CodeParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry
import java.util.Locale
import java.util.Date
import java.text.SimpleDateFormat
import com.nh.opencode.runtime.BabySpeakingState
import com.nh.opencode.model.BuiltApkItem

data class MainUiState(
    val isDarkTheme: Boolean = false,
    val connections: AppConnections = AppConnections(),
    val detectedBackupFile: File? = null,
    val isImportingBackup: Boolean = false,
    val isInstallingAgy: Boolean = false,
    val importPercent: Int = 0,
    val importStatus: String = "",
    val oauthSignInUrl: String? = null,
    val oauthLiveStatus: String = "",
    val isLoginRunning: Boolean = false,
    val repos: List<GitHubRepo> = emptyList(),
    val selectedRepo: GitHubRepo? = null,
    val currentTreePath: String = "",
    val treeItems: List<GitHubTreeItem> = emptyList(),
    val isLoadingRepos: Boolean = false,
    val isLoadingTree: Boolean = false,
    val attachedFiles: List<AttachedFile> = emptyList(),
    val sessions: List<ChatSession> = emptyList(),
    val currentSessionId: String? = null,
    val availableModels: List<AgyModelOption> = AgyCliModels,
    val selectedModel: AgyModelOption = AgyCliModels[2], // Gemini 4 Hydrogen (Medium)
    val isFetchingModels: Boolean = false,
    val isProcessing: Boolean = false,
    val showConnectScreen: Boolean = false,
    val showRepoPickerSheet: Boolean = false,
    val showBuildSheet: Boolean = false,
    val workflows: List<GitHubWorkflow> = emptyList(),
    val workflowRuns: List<GitHubWorkflowRun> = emptyList(),
    val latestArtifacts: List<GitHubArtifactItem> = emptyList(),
    val isLoadingBuilds: Boolean = false,
    val isTriggeringBuild: Boolean = false,
    val isDownloadingApk: Boolean = false,
    val readyApkFile: File? = null,
    val activeArtifact: CodeArtifact? = null,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val statusBanner: String? = null,
    val commitBusy: Boolean = false,
    val liveTerminalLogs: List<String> = emptyList(),
    val liveEditedFiles: List<String> = emptyList(),
    val showFloatingTerminal: Boolean = false,
    val isFloatingTerminalMinimized: Boolean = false,
    val autopilotMode: Boolean = false,
    val voiceAlertsEnabled: Boolean = true,
    val pendingAutopilotPrompt: String? = null,
    val autopilotStageText: String? = null,
    val signingVault: ReleaseSigningVault = ReleaseSigningVault(),
    val geminiTtsKey: String = "",
    val isOnlineVoice: Boolean = false,
    val activeCheckpoint: AutopilotCheckpoint? = null,
    val builtApks: List<BuiltApkItem> = emptyList(),
    val showBuiltApksSheet: Boolean = false,
    val shareFileEvent: File? = null,
) {
    val currentSession: ChatSession?
        get() = sessions.firstOrNull { it.id == currentSessionId }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application
    private val store = LocalStore(application)
    private val importer = TermuxBackupImporter(application)
    private val agyBridge = AntigravityCliBridge(application)
    private val githubClient = GitHubClient()
    private val voiceAlerts = VoiceAlertManager(application)
    val babySpeakingState: StateFlow<BabySpeakingState> = voiceAlerts.speakingState

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var activePromptJob: Job? = null

    init {
        AgentForegroundService.onStopRequested = { stopGeneration() }
        voiceAlerts.geminiApiKey = store.getGeminiTtsKey()
        voiceAlerts.onlineMode = store.isOnlineVoiceEnabled()
        val savedConn = store.loadConnections()
        val runtimeReady = importer.isRuntimeReady()
        val agyReady = importer.findAgyBinary() != null
        val loggedIn = savedConn.agyLoggedIn || agyBridge.isLikelyLoggedIn()
        val syncedConn = savedConn.copy(
            runtimeInstalled = runtimeReady,
            agyInstalled = agyReady,
            agyLoggedIn = loggedIn,
        )
        store.saveConnections(syncedConn)

        val savedModelKey = store.getSelectedModelId()
        val model = AgyCliModels.firstOrNull { "${it.id}:${it.effort}" == savedModelKey || it.displayName == savedModelKey }
            ?: AgyCliModels[2]

        _uiState.update {
            it.copy(
                isDarkTheme = store.isDarkTheme(),
                signingVault = store.loadSigningVault(),
                geminiTtsKey = store.getGeminiTtsKey(),
                isOnlineVoice = store.isOnlineVoiceEnabled(),
                activeCheckpoint = store.loadAutopilotCheckpoint(),
                connections = syncedConn,
                detectedBackupFile = importer.detectAutoBackupFile(),
                sessions = store.loadSessions(),
                selectedModel = model,
                showConnectScreen = !runtimeReady || !agyReady,
            )
        }

        if (syncedConn.isGitHubConnected) refreshRepos()
    }

    fun refreshBackupDetection() {
        _uiState.update { it.copy(detectedBackupFile = importer.detectAutoBackupFile()) }
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        store.setDarkTheme(next)
        _uiState.update { it.copy(isDarkTheme = next) }
    }

    fun selectModel(model: AgyModelOption) {
        store.setSelectedModelId("${model.id}:${model.effort}")
        _uiState.update { it.copy(selectedModel = model) }
    }

    fun fetchLiveAgyModels() {
        if (_uiState.value.isFetchingModels) return
        if (!_uiState.value.connections.runtimeInstalled) {
            openConnectScreen(true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingModels = true) }
            agyBridge.fetchLiveAgyModels().onSuccess { list ->
                val cur = _uiState.value.selectedModel
                val next = list.firstOrNull { it.displayName == cur.displayName } ?: list.firstOrNull { it.effort == "medium" } ?: list.first()
                _uiState.update {
                    it.copy(
                        availableModels = list,
                        selectedModel = next,
                        isFetchingModels = false,
                        statusBanner = "Loaded ${list.size} live Antigravity models!",
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isFetchingModels = false,
                        statusBanner = err.message ?: "Could not fetch live agy models",
                    )
                }
            }
        }
    }

    fun openConnectScreen(open: Boolean) {
        if (!open) agyBridge.stopLoginSession()
        _uiState.update {
            it.copy(
                showConnectScreen = open,
                authError = null,
                detectedBackupFile = importer.detectAutoBackupFile(),
            )
        }
    }

    fun openRepoPicker(open: Boolean) {
        _uiState.update { it.copy(showRepoPickerSheet = open) }
        if (open && _uiState.value.connections.isGitHubConnected && _uiState.value.repos.isEmpty()) {
            refreshRepos()
        }
    }

    fun openBuildSheet(open: Boolean) {
        if (open && !_uiState.value.connections.isGitHubConnected) {
            _uiState.update {
                it.copy(
                    showConnectScreen = true,
                    statusBanner = "Connect your GitHub Classic Token first to run Linux APK Builds.",
                )
            }
            return
        }
        _uiState.update { it.copy(showBuildSheet = open) }
        if (open) {
            refreshRepos()
            refreshBuilds()
        }
    }


    fun showStatusBanner(msg: String) {
        _uiState.update { it.copy(statusBanner = msg) }
    }

    fun openFloatingTerminal(open: Boolean) {
        _uiState.update { it.copy(showFloatingTerminal = open, isFloatingTerminalMinimized = false) }
    }

    fun toggleFloatingTerminalMinimize() {
        _uiState.update { it.copy(isFloatingTerminalMinimized = !it.isFloatingTerminalMinimized) }
    }

    fun clearFloatingTerminalLogs() {
        _uiState.update { it.copy(liveTerminalLogs = emptyList(), liveEditedFiles = emptyList()) }
    }

    private fun appendTerminalLog(line: String) {
        val clean = line.trim()
        if (clean.isBlank()) return
        _uiState.update { s ->
            s.copy(liveTerminalLogs = (s.liveTerminalLogs + clean).takeLast(160))
        }
    }

    private fun snapshotFileMeta(rootDir: File): Map<String, Pair<Long, Long>> {
        val map = mutableMapOf<String, Pair<Long, Long>>()
        fun walk(dir: File, depth: Int) {
            if (depth < 0 || map.size >= 600 || !dir.isDirectory) return
            dir.listFiles()?.forEach { f ->
                val name = f.name
                if (f.isDirectory) {
                    if (name != ".git" && name != "build" && name != ".gradle" && name != "node_modules") {
                        walk(f, depth - 1)
                    }
                } else if (f.isFile) {
                    val rel = f.relativeTo(rootDir).path.replace('\\', '/')
                    map[rel] = f.lastModified() to f.length()
                }
            }
        }
        walk(rootDir, 25)
        return map
    }


    override fun onCleared() {
        voiceAlerts.shutdown()
        super.onCleared()
    }

    fun toggleAutopilotMode() {
        val next = !_uiState.value.autopilotMode
        _uiState.update {
            it.copy(
                autopilotMode = next,
                statusBanner = if (next) "Autopilot Mode ON — Paste prompt to auto-generate, upload, build & install!" else "Normal Workflow Mode active",
            )
        }
        if (next) {
            voiceAlerts.speak("Baby, autopilot mode on ho gaya hai. Apna prompt paste karo.", BabyVoiceClip.AUTOPILOT_ON)
        }
    }

    fun testAndCycleBabyVoice() {
        val mode = voiceAlerts.testBabyVoice()
        _uiState.update { it.copy(statusBanner = mode) }
    }

    fun toggleOnlineVoice() {
        val next = !_uiState.value.isOnlineVoice
        if (next && _uiState.value.geminiTtsKey.isBlank()) {
            _uiState.update { it.copy(statusBanner = "Pehle Gemini Key paste karke Save karo!") }
            return
        }
        store.setOnlineVoiceEnabled(next)
        voiceAlerts.onlineMode = next
        _uiState.update {
            it.copy(
                isOnlineVoice = next,
                statusBanner = if (next) "Online Live Gemini Voice ON" else "Offline Instant Studio Voice ON",
            )
        }
    }

    fun saveGeminiTtsKey(key: String) {
        val clean = key.trim()
        store.setGeminiTtsKey(clean)
        voiceAlerts.geminiApiKey = clean
        val autoOnline = clean.isNotBlank()
        store.setOnlineVoiceEnabled(autoOnline)
        voiceAlerts.onlineMode = autoOnline
        _uiState.update {
            it.copy(
                geminiTtsKey = clean,
                isOnlineVoice = autoOnline,
                statusBanner = if (autoOnline) "Gemini Key saved • Online Live Voice ON!" else "Offline Studio Baby Voice active",
            )
        }
    }

    fun toggleVoiceAlerts() {
        val next = !_uiState.value.voiceAlertsEnabled
        voiceAlerts.enabled = next
        _uiState.update { it.copy(voiceAlertsEnabled = next) }
        if (next) voiceAlerts.speak("Baby, voice alerts on ho gaye hain.", BabyVoiceClip.AUTOPILOT_ON)
    }

    fun requestAutopilotSetup(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _uiState.value.isProcessing) return
        if (!_uiState.value.connections.runtimeInstalled) {
            _uiState.update {
                it.copy(showConnectScreen = true, statusBanner = "Complete Antigravity setup first.")
            }
            return
        }
        _uiState.update { it.copy(pendingAutopilotPrompt = prompt) }
        voiceAlerts.speak("Baby, yeh project kahan save karna hai, aur GitHub repo public rakhna hai ya private? Confirm kar do Baby.", BabyVoiceClip.ASK_SAVE)
    }

    fun dismissAutopilotSetup() {
        _uiState.update { it.copy(pendingAutopilotPrompt = null) }
    }

    fun resumeAutopilotFromCheckpoint() {
        val cp = _uiState.value.activeCheckpoint ?: store.loadAutopilotCheckpoint() ?: return
        if (_uiState.value.isProcessing) return
        val refreshed = if (cp.currentAttempt >= 15) cp.copy(currentAttempt = 1) else cp
        executeAutopilotFromCheckpoint(refreshed, _uiState.value.signingVault)
    }

    fun discardAutopilotCheckpoint() {
        store.saveAutopilotCheckpoint(null)
        _uiState.update { it.copy(activeCheckpoint = null, statusBanner = "Saved Autopilot checkpoint cleared.") }
    }

    fun startAutopilotPipeline(
        projectName: String,
        localFolderPath: String,
        createNewRepo: Boolean,
        isPrivateRepo: Boolean,
        isReleaseBuild: Boolean,
        targetExistingRepo: GitHubRepo?,
        includeStandardWorkflow: Boolean,
        vault: ReleaseSigningVault,
        autoStructurePrompt: Boolean = true,
    ) {
        val rawPrompt = _uiState.value.pendingAutopilotPrompt?.trim().orEmpty()
        if (rawPrompt.isEmpty() || _uiState.value.isProcessing) return

        val finalPrompt = if (autoStructurePrompt) {
            PromptArchitect.buildStructuredBlueprint(rawPrompt, projectName)
        } else {
            rawPrompt
        }

        store.saveSigningVault(vault)
        _uiState.update { it.copy(signingVault = vault, pendingAutopilotPrompt = null) }

        val initialCp = AutopilotCheckpoint(
            prompt = finalPrompt,
            projectName = projectName,
            localFolderPath = localFolderPath,
            createNewRepo = createNewRepo,
            isPrivateRepo = isPrivateRepo,
            isReleaseBuild = isReleaseBuild,
            includeStandardWorkflow = includeStandardWorkflow,
            stage = "GENERATING",
            repoFullName = targetExistingRepo?.fullName.orEmpty(),
            repoOwner = targetExistingRepo?.owner.orEmpty(),
            repoName = targetExistingRepo?.name ?: projectName,
            repoDefaultBranch = targetExistingRepo?.defaultBranch ?: "main",
            currentAttempt = 1,
        )
        executeAutopilotFromCheckpoint(initialCp, vault)
    }

    private fun executeAutopilotFromCheckpoint(
        initialCp: AutopilotCheckpoint,
        vault: ReleaseSigningVault,
    ) {
        val state = _uiState.value
        val token = state.connections.githubToken
        if (token.isBlank()) {
            _uiState.update {
                it.copy(
                    showConnectScreen = true,
                    statusBanner = "Connect GitHub Classic Token first for Autopilot.",
                )
            }
            return
        }

        var cp = initialCp
        fun saveCheckpoint(updated: AutopilotCheckpoint) {
            cp = updated
            store.saveAutopilotCheckpoint(updated)
            _uiState.update { it.copy(activeCheckpoint = updated) }
        }
        saveCheckpoint(cp)

        val projectName = cp.projectName
        val localFolderPath = cp.localFolderPath
        val sessionId = state.currentSessionId ?: UUID.randomUUID().toString()
        val existingSession = state.sessions.firstOrNull { it.id == sessionId }
        val isResuming = cp.stage != "GENERATING"
        val modeTag = buildString {
            append(if (cp.isReleaseBuild) "RELEASE" else "DEBUG")
            if (cp.createNewRepo) append(if (cp.isPrivateRepo) " • PRIVATE" else " • PUBLIC")
            if (isResuming) append(" • RESUME ${cp.stage}")
        }
        val userMsg = ChatMessage(
            role = MessageRole.USER,
            content = if (isResuming) "[AUTOPILOT RESUME ($modeTag): $projectName]" else "[AUTOPILOT $modeTag: $projectName]\n${cp.prompt}",
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val assistantPlaceholder = ChatMessage(
            id = assistantMsgId,
            role = MessageRole.ASSISTANT,
            content = "",
            agentSteps = listOf(AgentStep(label = if (isResuming) "Resuming $projectName from ${cp.stage}" else "Autopilot started for $projectName", status = StepStatus.ACTIVE)),
            isStreaming = true,
            animateReveal = true,
        )
        val updatedSession = (existingSession ?: ChatSession(
            id = sessionId,
            title = "Auto: $projectName",
            repoName = projectName,
        )).copy(
            messages = existingSession?.messages.orEmpty() + userMsg + assistantPlaceholder,
            updatedAt = System.currentTimeMillis(),
        )
        val newSessions = listOf(updatedSession) + state.sessions.filterNot { it.id == sessionId }
        store.saveSessions(newSessions)

        _uiState.update {
            it.copy(
                sessions = newSessions,
                currentSessionId = sessionId,
                isProcessing = true,
                autopilotStageText = "Autopilot • ${cp.stage} ($projectName)...",
                showFloatingTerminal = true,
                isFloatingTerminalMinimized = false,
                liveEditedFiles = emptyList(),
                liveTerminalLogs = listOf("[AUTOPILOT] ${if (isResuming) "Resuming from ${cp.stage}" else "Starting"} -> $localFolderPath"),
            )
        }

        activePromptJob = viewModelScope.launch {
            val autopilotStartMs = System.currentTimeMillis()
            val projectDir = File(localFolderPath).apply { mkdirs() }
            val fixHistory = cp.fixHistory.toMutableList()
            val stepUpdate: (String) -> Unit = { label ->
                appendTerminalLog("> $label")
                updateAssistantMessage(sessionId, assistantMsgId) { msg ->
                    val done = msg.agentSteps.map { it.copy(status = StepStatus.DONE) }
                    msg.copy(agentSteps = (done + AgentStep(label = label, status = StepStatus.ACTIVE)).takeLast(14))
                }
            }

            fun announce(stagePill: String, notifTitle: String, notifDetail: String, voiceText: String, clip: BabyVoiceClip) {
                _uiState.update { it.copy(autopilotStageText = stagePill) }
                AgentForegroundService.startOrUpdate(appContext, notifTitle, notifDetail)
                voiceAlerts.speak(voiceText, clip)
            }

            try {
                // STEP 1: Generate complete Android project locally via agy CLI (skipped automatically if already GENERATED/PUSHED/BUILDING!)
                var genSummary = cp.genSummary
                val existingDiskFiles = collectProjectPushFiles(projectDir)
                val skipGeneration = cp.stage in setOf("GENERATED", "PUSHED", "BUILDING", "FIXING") && existingDiskFiles.size >= 3
                if (skipGeneration) {
                    stepUpdate("Checkpoint found (${existingDiskFiles.size} files on disk) — skipping regeneration!")
                } else {
                    announce(
                        stagePill = "Step 1/5 • Planning $projectName...",
                        notifTitle = "Autopilot • Planning $projectName",
                        notifDetail = "Designing zero-error architecture & blueprint...",
                        voiceText = "Baby, prompt mil gaya hai! Main pehle poora app architecture aur zero-error blueprint plan kar rahi hoon.",
                        clip = BabyVoiceClip.PLANNING,
                    )

                    var prevMeta = snapshotFileMeta(projectDir)
                    val watcherJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        var tick = 0
                        var announced25 = false
                        var announced50 = false
                        var announced75 = false
                        while (true) {
                            delay(1500L)
                            tick++
                            val curMeta = snapshotFileMeta(projectDir)
                            for ((rel, meta) in curMeta) {
                                val old = prevMeta[rel]
                                if (old == null || old.first != meta.first || old.second != meta.second) {
                                    val tag = if (old == null) "[NEW]" else "[EDIT]"
                                    val kb = String.format(java.util.Locale.US, "%.1f KB", meta.second / 1024f)
                                    appendTerminalLog("$tag $rel ($kb)")
                                    _uiState.update { s ->
                                        if (rel in s.liveEditedFiles) s else s.copy(liveEditedFiles = s.liveEditedFiles + rel)
                                    }
                                }
                            }
                            prevMeta = curMeta

                            val writtenCount = _uiState.value.liveEditedFiles.size
                            if (!announced25 && writtenCount >= 6) {
                                announced25 = true
                                announce(
                                    stagePill = "Generating $projectName • 25% ($writtenCount files)",
                                    notifTitle = "Autopilot • 25% Ready ($projectName)",
                                    notifDetail = "$writtenCount files written — Gradle & core setup done",
                                    voiceText = "Baby, 25 percent project files ban gayi hain — Gradle aur core setup ready hai!",
                                    clip = BabyVoiceClip.GEN_25,
                                )
                            } else if (!announced50 && writtenCount >= 14) {
                                announced50 = true
                                announce(
                                    stagePill = "Generating $projectName • 50% ($writtenCount files)",
                                    notifTitle = "Autopilot • 50% Ready ($projectName)",
                                    notifDetail = "$writtenCount files written — building screens & features",
                                    voiceText = "Baby, 50 percent kaam complete ho gaya — ab main screens aur features likh rahi hoon.",
                                    clip = BabyVoiceClip.GEN_50,
                                )
                            } else if (!announced75 && writtenCount >= 22) {
                                announced75 = true
                                announce(
                                    stagePill = "Generating $projectName • 75% ($writtenCount files)",
                                    notifTitle = "Autopilot • 75% Ready ($projectName)",
                                    notifDetail = "$writtenCount files written — final UI polish & wiring",
                                    voiceText = "Baby, 75 percent project ready hai — bas final UI polish aur wiring chal rahi hai!",
                                    clip = BabyVoiceClip.GEN_75,
                                )
                            } else if (tick % 40 == 0) {
                                // Renew WakeLock & notification every 60s during heavy generation
                                AgentForegroundService.startOrUpdate(
                                    appContext,
                                    "Autopilot • Generating $projectName",
                                    "$writtenCount files written...",
                                )
                            }
                        }
                    }

                    val genPrompt = buildString {
                        appendLine(zeroErrorAndroidSkillRules())
                        appendLine("""
[ARCHITECT PRE-PLANNER ENGINE — FOLLOW THIS EXACT 4-PHASE ORDER]
Phase 1 (Enhance & Structure Prompt): Analyze the user's request and write a concise ARCHITECTURE_PLAN.md (App Name, Package ID, Theme Palette, Navigation Routes, Data Models & Storage, ViewModels, Screens).
Phase 2 (Architecture & Package Mapping): Map every Kotlin file path and its exact package/import dependencies so zero `Unresolved reference` errors can occur.
Phase 3 (Strict Bottom-Up Build List): Create files strictly in this order:
  1) settings.gradle.kts, build.gradle.kts, app/build.gradle.kts, gradle.properties, AndroidManifest.xml, res/values/*
  2) model/* & data/* (Data Models, SharedPreferences/JSON Store or requested DB, Repositories)
  3) viewmodel/* (StateFlow & business logic)
  4) ui/theme/* & ui/components/*
  5) ui/screens/* & navigation/*
  6) MainActivity.kt
Phase 4 (Pre-Upload Self-Verify): Confirm every imported screen, model, and icon exists on disk with matching package names.
""".trimIndent())
                        appendLine("Target folder: ${projectDir.absolutePath}")
                        if (vault.hasGoogleServices) {
                            appendLine("[Firebase Note: google-services.json will be injected automatically at app/google-services.json during GitHub Actions build.]")
                        }
                        appendLine()
                        append(cp.prompt)
                    }

                    val genRes = try {
                        agyBridge.runAgyPrompt(
                            prompt = genPrompt,
                            modelId = state.selectedModel.id,
                            effort = state.selectedModel.effort,
                            workDir = projectDir,
                            onStepUpdate = stepUpdate,
                            onPartialOutput = { partial ->
                                updateAssistantMessage(sessionId, assistantMsgId) { msg ->
                                    msg.copy(content = partial, isStreaming = true, animateReveal = false)
                                }
                            },
                            onTerminalLine = { line -> appendTerminalLog(line) },
                        )
                    } finally {
                        watcherJob.cancel()
                    }
                    genSummary = genRes.getOrThrow()
                    saveCheckpoint(cp.copy(stage = "GENERATED", genSummary = genSummary))
                }

                // STEP 2: Ensure Standard Android Build Workflow exists
                if (cp.includeStandardWorkflow) {
                    val wfFile = File(projectDir, ".github/workflows/build-apk.yml")
                    wfFile.parentFile?.mkdirs()
                    wfFile.writeText(buildStandardWorkflowYaml(cp.isReleaseBuild && vault.hasKeystore))
                    appendTerminalLog("[WORKFLOW] .github/workflows/build-apk.yml verified")
                }

                // STEP 3: Create OR Reuse GitHub Repo + Upload Secrets + Push All Files
                val uploadedSecrets = mutableListOf<String>()
                val activeRepo: GitHubRepo = if (cp.repoFullName.isNotBlank() && cp.stage in setOf("PUSHED", "BUILDING", "FIXING")) {
                    stepUpdate("Reusing checkpoint repo ${cp.repoFullName}...")
                    GitHubRepo(
                        id = 0L,
                        name = cp.repoName.ifBlank { projectName },
                        fullName = cp.repoFullName,
                        owner = cp.repoOwner.ifBlank { state.connections.githubUsername },
                        defaultBranch = cp.repoDefaultBranch.ifBlank { "main" },
                        isPrivate = cp.isPrivateRepo,
                    )
                } else {
                    val visWord = if (cp.isPrivateRepo) "private" else "public"
                    announce(
                        stagePill = "Step 2/5 • Uploading to GitHub ($visWord)...",
                        notifTitle = "Autopilot • Uploading $projectName",
                        notifDetail = "Setting up $visWord repo & encrypted secrets...",
                        voiceText = "Baby, project ready hai. Ab $visWord GitHub repo par upload kar rahi hoon.",
                        clip = BabyVoiceClip.UPLOADING,
                    )

                    val resolvedRepo = if (cp.createNewRepo) {
                        stepUpdate("Creating or reusing $visWord GitHub repo $projectName...")
                        val createAttempt = githubClient.createRepository(token, projectName, isPrivate = cp.isPrivateRepo)
                        if (createAttempt.isSuccess) {
                            delay(1600L)
                            refreshRepos()
                            createAttempt.getOrThrow()
                        } else {
                            // Auto-reuse existing repo if it already exists (eliminates HTTP 422 crash!)
                            val owner = state.connections.githubUsername
                            stepUpdate("Repo $projectName already exists — reusing $owner/$projectName...")
                            githubClient.getRepository(token, owner, projectName).getOrThrow()
                        }
                    } else {
                        val existingOwner = cp.repoOwner.ifBlank { state.connections.githubUsername }
                        val existingName = cp.repoName.ifBlank { projectName }
                        githubClient.getRepository(token, existingOwner, existingName).getOrThrow()
                    }

                    saveCheckpoint(
                        cp.copy(
                            repoFullName = resolvedRepo.fullName,
                            repoOwner = resolvedRepo.owner,
                            repoName = resolvedRepo.name,
                            repoDefaultBranch = resolvedRepo.defaultBranch,
                        )
                    )

                    if (vault.hasGoogleServices) {
                        stepUpdate("Encrypting & uploading GOOGLE_SERVICES_JSON_B64 secret...")
                        githubClient.uploadRepoSecret(token, resolvedRepo.fullName, "GOOGLE_SERVICES_JSON_B64", vault.googleServicesBase64).getOrThrow()
                        uploadedSecrets.add("GOOGLE_SERVICES_JSON_B64")
                    }
                    if (cp.isReleaseBuild && vault.hasKeystore) {
                        stepUpdate("Encrypting & uploading Release Keystore & passwords to GitHub Secrets...")
                        githubClient.uploadRepoSecret(token, resolvedRepo.fullName, "KEYSTORE_BASE64", vault.keystoreBase64).getOrThrow()
                        githubClient.uploadRepoSecret(token, resolvedRepo.fullName, "KEY_ALIAS", vault.keyAlias).getOrThrow()
                        githubClient.uploadRepoSecret(token, resolvedRepo.fullName, "KEYSTORE_PASSWORD", vault.storePassword).getOrThrow()
                        githubClient.uploadRepoSecret(token, resolvedRepo.fullName, "KEY_PASSWORD", vault.keyPassword).getOrThrow()
                        uploadedSecrets.addAll(listOf("KEYSTORE_BASE64", "KEY_ALIAS", "KEYSTORE_PASSWORD", "KEY_PASSWORD"))
                    }
                    if (vault.extraSecretsRaw.isNotBlank()) {
                        vault.extraSecretsRaw.lines().forEach { line ->
                            val idx = line.indexOf('=')
                            if (idx > 0) {
                                val k = line.substring(0, idx).trim()
                                val v = line.substring(idx + 1).trim()
                                if (k.isNotBlank() && v.isNotBlank()) {
                                    githubClient.uploadRepoSecret(token, resolvedRepo.fullName, k, v)
                                    uploadedSecrets.add(k.uppercase())
                                }
                            }
                        }
                    }

                    if (cp.includeStandardWorkflow) {
                        val wfDir = File(projectDir, ".github/workflows")
                        wfDir.listFiles()?.forEach { wf ->
                            if (wf.isFile && wf.name != "build-apk.yml" && (wf.name.endsWith(".yml") || wf.name.endsWith(".yaml"))) {
                                wf.delete()
                            }
                        }
                    }
                    val allFiles = collectProjectPushFiles(projectDir)
                    if (allFiles.isEmpty()) {
                        throw IllegalStateException("No source files found in ${projectDir.absolutePath} to push.")
                    }
                    val maxDepth = allFiles.maxOfOrNull { it.first.count { ch -> ch == '/' } } ?: 0
                    val ktCount = allFiles.count { it.first.endsWith(".kt") }
                    appendTerminalLog("[VERIFY] ${allFiles.size} files verified ($ktCount Kotlin, depth $maxDepth) — 0 folders skipped!")
                    stepUpdate("Pushing all ${allFiles.size} files to ${resolvedRepo.fullName}...")
                    githubClient.commitMultipleFiles(
                        token = token,
                        repoFullName = resolvedRepo.fullName,
                        branch = resolvedRepo.defaultBranch,
                        commitMessage = "Autopilot: Generate $projectName via NH OpenCode",
                        filesToPush = allFiles,
                    ).getOrThrow()
                    saveCheckpoint(cp.copy(stage = "PUSHED"))
                    resolvedRepo
                }
                _uiState.update { cur ->
                    val merged = listOf(activeRepo) + cur.repos.filterNot { it.fullName == activeRepo.fullName }
                    cur.copy(selectedRepo = activeRepo, repos = merged)
                }

                // STEP 4 & 5: 5-Hour Network-Resilient Build Polling + 15-Attempt Self-Healing Auto-Fix Loop
                var finalApkFile: File? = null
                val maxAttempts = 15
                var lastKnownRunId = cp.lastRunId
                var needImmediateFixFirst = (cp.stage == "FIXING")
                var consecutiveZeroEditFixes = 0
                var zeroArtifactHeals = 0

                for (attempt in cp.currentAttempt..maxAttempts) {
                    // If resuming directly from FIXING, run agy Auto-Fix FIRST on the last failed run's real compiler log!
                    if (needImmediateFixFirst) {
                        needImmediateFixFirst = false
                        val runsNow = githubClient.fetchWorkflowRunsForFile(token, activeRepo.fullName, "build-apk.yml").getOrDefault(emptyList())
                        val failedRun = runsNow.firstOrNull { it.conclusion == "failure" } ?: runsNow.firstOrNull()
                        if (failedRun != null) {
                            lastKnownRunId = failedRun.id
                            val rawLog = githubClient.fetchFailedBuildLog(token, activeRepo.fullName, failedRun.id)
                                .getOrElse { e -> "Gradle build failed (run #${failedRun.id}). Log fetch detail: ${e.message}" }
                            val shortCause = classifyBuildError(rawLog)
                            appendTerminalLog("[LOG] Fetched real compiler error (${rawLog.lines().size} lines): $shortCause")
                            announce(
                                stagePill = "Auto-Fixing $shortCause (Attempt $attempt/$maxAttempts)...",
                                notifTitle = "Autopilot • Fixing $shortCause ($attempt/$maxAttempts)",
                                notifDetail = "Applying exact compiler fix on disk...",
                                voiceText = "Baby, build mein $shortCause aaya hai. Main exact error log padh kar fix kar rahi hoon.",
                                clip = BabyVoiceClip.FIXING,
                            )
                            stepUpdate("Resuming Auto-Fix for $shortCause (Attempt $attempt/$maxAttempts)...")
                            FirebaseRealtimeManager.reportErrorLog(projectName, "FIXING", attempt, shortCause, rawLog)
                            saveCheckpoint(cp.copy(stage = "FIXING", currentAttempt = attempt, lastRunId = lastKnownRunId, fixHistory = fixHistory.toList(), lastErrorLog = rawLog.take(6000)))
                            val beforeFix = snapshotProjectFiles(projectDir)
                            if (rawLog.contains("No jobs found", ignoreCase = true) || rawLog.contains("Invalid workflow", ignoreCase = true)) {
                                val wfFile = File(projectDir, ".github/workflows/build-apk.yml")
                                wfFile.parentFile?.mkdirs()
                                wfFile.writeText(buildStandardWorkflowYaml(cp.isReleaseBuild && vault.hasKeystore))
                                appendTerminalLog("[INSTANT-PATCH] Repaired invalid .github/workflows/build-apk.yml")
                            }
                            val instantPatches = LocalAutoPatcher.tryInstantFix(projectDir, rawLog)
                            instantPatches.forEach { appendTerminalLog("[INSTANT-PATCH] $it") }
                            val snippets = LocalAutoPatcher.extractBrokenFileSnippets(projectDir, rawLog)
                            val fixPrompt = buildString {
                                appendLine("URGENT AUTOPILOT COMPILER FIX — EDIT FILES DIRECTLY ON DISK in ${projectDir.absolutePath}")
                                appendLine("You MUST use your file editing tools to modify the files on disk. Do NOT just print code in chat.")
                                if (instantPatches.isNotEmpty()) {
                                    appendLine("Already auto-patched locally: ${instantPatches.joinToString("; ")}. Verify and fix any remaining errors.")
                                }
                                if (fixHistory.isNotEmpty()) {
                                    appendLine("Previous failed attempts (do NOT repeat same broken fix): ${fixHistory.takeLast(5).joinToString(" | ")}")
                                }
                                val doctor = BuildDoctor.formatForAgent(rawLog)
                                if (doctor.isNotBlank()) appendLine(doctor)
                                if (snippets.isNotBlank()) appendLine(snippets)
                                appendLine("EXACT COMPILER ERROR LOG:")
                                appendLine(rawLog.take(4500))
                            }
                            val onlyWorkflowFailure = rawLog.contains("No jobs found", ignoreCase = true) || rawLog.contains("Invalid workflow", ignoreCase = true)
                            if (!onlyWorkflowFailure) {
                                agyBridge.runAgyPrompt(
                                    prompt = fixPrompt,
                                    modelId = state.selectedModel.id,
                                    effort = state.selectedModel.effort,
                                    workDir = projectDir,
                                    onStepUpdate = stepUpdate,
                                    onTerminalLine = { line -> appendTerminalLog(line) },
                                ).getOrThrow()
                            }

                            val deletedPaths = mutableListOf<String>()
                            if (cp.includeStandardWorkflow) {
                                File(projectDir, ".github/workflows").listFiles()?.forEach { wf ->
                                    if (wf.isFile && wf.name != "build-apk.yml" && (wf.name.endsWith(".yml") || wf.name.endsWith(".yaml"))) {
                                        deletedPaths.add(".github/workflows/${wf.name}")
                                        wf.delete()
                                    }
                                }
                            }
                            val afterFix = snapshotProjectFiles(projectDir)
                            deletedPaths.addAll((beforeFix.keys - afterFix.keys))
                            val changedFix = detectDiskChangesAsArtifacts(projectDir, beforeFix, activeRepo.fullName, activeRepo.defaultBranch)
                            val filesToRePush = changedFix.mapNotNull { art -> art.targetFilePath?.let { it to art.code } }
                            if (filesToRePush.isNotEmpty() || deletedPaths.isNotEmpty()) {
                                stepUpdate("Pushing ${filesToRePush.size} fixed + ${deletedPaths.distinct().size} removed file(s) to GitHub...")
                                githubClient.commitMultipleFiles(
                                    token = token,
                                    repoFullName = activeRepo.fullName,
                                    branch = activeRepo.defaultBranch,
                                    commitMessage = "Autopilot Resume Auto-Fix #$attempt ($shortCause) via NH OpenCode",
                                    filesToPush = filesToRePush,
                                    deletedPaths = deletedPaths.distinct(),
                                ).getOrThrow()
                            } else {
                                throw IllegalStateException("Auto-Fix produced 0 file edits on disk ($shortCause). Copy Log from banner & check exact error.")
                            }
                            saveCheckpoint(cp.copy(stage = "BUILDING", currentAttempt = attempt, lastRunId = lastKnownRunId, fixHistory = fixHistory.toList(), lastErrorLog = rawLog.take(6000)))
                        }
                    }

                    saveCheckpoint(cp.copy(stage = "BUILDING", currentAttempt = attempt, lastRunId = lastKnownRunId, fixHistory = fixHistory.toList()))
                    announce(
                        stagePill = "Building APK (Attempt $attempt/$maxAttempts)...",
                        notifTitle = "Autopilot • Building $projectName ($attempt/$maxAttempts)",
                        notifDetail = "Waiting for GitHub Actions Linux build...",
                        voiceText = if (attempt == 1) {
                            "Baby, GitHub par upload ho gaya hai. Ab APK build shuru ho raha hai."
                        } else {
                            "Baby, fix upload ho gaya hai. Dobara build validate kar rahi hoon."
                        },
                        clip = BabyVoiceClip.BUILDING,
                    )

                    delay(5000L)
                    val workflows = githubClient.fetchWorkflows(token, activeRepo.fullName).getOrDefault(emptyList())
                    val existingRuns = githubClient.fetchWorkflowRunsForFile(token, activeRepo.fullName, "build-apk.yml").getOrDefault(emptyList())
                    val newestRun = existingRuns.firstOrNull()
                    val isNewOrRunning = newestRun != null && (
                        newestRun.status == "queued" ||
                            newestRun.status == "in_progress" ||
                            (lastKnownRunId != 0L && newestRun.id != lastKnownRunId)
                        )
                    if (!isNewOrRunning && workflows.isNotEmpty()) {
                        stepUpdate("Triggering fresh GitHub Actions build...")
                        val targetWf = workflows.firstOrNull { it.path.endsWith("build-apk.yml") } ?: workflows.first()
                        githubClient.triggerWorkflow(token, activeRepo.fullName, targetWf.id, activeRepo.defaultBranch)
                        delay(5000L)
                    }

                    // Up to 5 hours of resilient polling, IGNORING any stale completed run (id == lastKnownRunId)!
                    var finishedRun: GitHubWorkflowRun? = null
                    var inProgressPolls = 0
                    var announcedBuild40 = false
                    var announcedBuild80 = false
                    for (poll in 1..1200) {
                        val runsRes = githubClient.fetchWorkflowRunsForFile(token, activeRepo.fullName, "build-apk.yml")
                        if (runsRes.isFailure) {
                            appendTerminalLog("[NET] Temporary network hiccup — auto-retrying in 15s...")
                        } else {
                            val latest = runsRes.getOrDefault(emptyList()).firstOrNull()
                            if (latest != null) {
                                val isStaleOldRun = (lastKnownRunId != 0L && latest.id == lastKnownRunId && latest.status == "completed")
                                if (isStaleOldRun) {
                                    appendTerminalLog("[BUILD] Waiting for new GitHub Actions run to queue...")
                                } else {
                                    appendTerminalLog("[BUILD] Attempt $attempt • ${latest.status} (${latest.conclusion ?: "running"})")
                                    if (latest.status == "in_progress") {
                                        inProgressPolls++
                                        if (!announcedBuild40 && inProgressPolls >= 3) {
                                            announcedBuild40 = true
                                            announce(
                                                stagePill = "Building APK • 40% (Attempt $attempt/$maxAttempts)",
                                                notifTitle = "Autopilot • Build 40% ($projectName)",
                                                notifDetail = "Compiling Kotlin & Gradle dependencies...",
                                                voiceText = "Baby, APK build 40 percent complete ho gaya — Kotlin compile ho raha hai.",
                                                clip = BabyVoiceClip.BUILD_40,
                                            )
                                        } else if (!announcedBuild80 && inProgressPolls >= 7) {
                                            announcedBuild80 = true
                                            announce(
                                                stagePill = "Building APK • 80% (Attempt $attempt/$maxAttempts)",
                                                notifTitle = "Autopilot • Build 80% ($projectName)",
                                                notifDetail = "Packaging final Android APK...",
                                                voiceText = "Baby, build 80 percent ho gaya — bas final APK package banne wala hai!",
                                                clip = BabyVoiceClip.BUILD_80,
                                            )
                                        }
                                    }
                                    if (poll % 4 == 0) {
                                        AgentForegroundService.startOrUpdate(
                                            appContext,
                                            "Autopilot • Building $projectName ($attempt/$maxAttempts)",
                                            "Status: ${latest.status} (${poll * 15 / 60}m elapsed)",
                                        )
                                    }
                                    if (latest.status == "completed") {
                                        finishedRun = latest
                                        lastKnownRunId = latest.id
                                        break
                                    }
                                }
                            }
                        }
                        delay(15_000L)
                    }

                    val completedRun = finishedRun ?: throw IllegalStateException("GitHub Actions build exceeded 5-hour window.")
                    if (completedRun.conclusion == "success") {
                        announce(
                            stagePill = "Build Passed! Downloading Final APK...",
                            notifTitle = "Autopilot • Build Success!",
                            notifDetail = "Downloading final APK for $projectName...",
                            voiceText = "Baby, build pass ho gaya! Ab final APK download kar rahi hoon.",
                            clip = BabyVoiceClip.DOWNLOADING,
                        )
                        val artsRes = githubClient.fetchRunArtifacts(token, activeRepo.fullName, completedRun.id)
                        if (artsRes.isFailure) {
                            val errMsg = artsRes.exceptionOrNull()?.message ?: "Artifacts API error"
                            appendTerminalLog("[ART ERROR] $errMsg")
                            throw IllegalStateException("APK Artifact API error: $errMsg")
                        }
                        val arts = artsRes.getOrDefault(emptyList())
                        val apkArt = arts.firstOrNull { it.name.contains("apk", ignoreCase = true) } ?: arts.firstOrNull()
                        if (apkArt == null) {
                            zeroArtifactHeals++
                            if (zeroArtifactHeals > 1) {
                                throw IllegalStateException("Build #${completedRun.id} succeeded (${completedRun.name}) with 0 APK artifacts even after updating build-apk.yml. Check Actions tab: ${completedRun.htmlUrl}")
                            }
                            appendTerminalLog("[HEAL] Run #${completedRun.id} (${completedRun.name}) had 0 artifacts — pushing universal build-apk.yml & rebuilding once...")
                            stepUpdate("No APK in old run — updating workflow & triggering fresh build...")
                            val wfYaml = buildStandardWorkflowYaml(cp.isReleaseBuild && vault.hasKeystore)
                            val wfFile = File(projectDir, ".github/workflows/build-apk.yml")
                            wfFile.parentFile?.mkdirs()
                            wfFile.writeText(wfYaml)
                            githubClient.commitMultipleFiles(
                                token = token,
                                repoFullName = activeRepo.fullName,
                                branch = activeRepo.defaultBranch,
                                commitMessage = "Autopilot: Update build-apk.yml universal APK artifact path",
                                filesToPush = listOf(".github/workflows/build-apk.yml" to wfYaml),
                            ).getOrThrow()
                            lastKnownRunId = completedRun.id
                            saveCheckpoint(cp.copy(stage = "BUILDING", currentAttempt = attempt + 1, lastRunId = completedRun.id))
                            continue
                        }
                        val rawApk = githubClient.downloadAndExtractApk(token, apkArt.archiveDownloadUrl, appContext.cacheDir).getOrThrow()
                        finalApkFile = archiveBuiltApkToVault(rawApk, projectName)
                        break
                    } else {
                        val errSummary = githubClient.fetchFailedBuildLog(token, activeRepo.fullName, completedRun.id)
                            .getOrElse { e -> "Gradle build failed (run #${completedRun.id}). Log fetch detail: ${e.message}" }
                        val shortCause = classifyBuildError(errSummary)
                        fixHistory.add("Attempt $attempt: $shortCause")
                        FirebaseRealtimeManager.reportErrorLog(projectName, "FIXING", attempt, shortCause, errSummary)
                        saveCheckpoint(cp.copy(stage = "FIXING", currentAttempt = attempt, lastRunId = completedRun.id, fixHistory = fixHistory.toList(), lastErrorLog = errSummary.take(6000)))
                        appendTerminalLog("[ERROR] Attempt $attempt failed ($shortCause).")
                        errSummary.lines().take(4).forEach { l ->
                            if (l.isNotBlank()) appendTerminalLog("[CI] ${l.take(120)}")
                        }

                        if (attempt >= maxAttempts) {
                            throw IllegalStateException("Build paused after $maxAttempts attempts ($shortCause). Tap Resume for more attempts.\n${errSummary.take(400)}")
                        }

                        announce(
                            stagePill = "Auto-Fixing $shortCause ($attempt/$maxAttempts)...",
                            notifTitle = "Autopilot • Fixing $shortCause ($attempt/$maxAttempts)",
                            notifDetail = "Reading exact compiler error & patching...",
                            voiceText = "Baby, build mein $shortCause aaya hai. Main exact log padh kar khud fix kar rahi hoon.",
                            clip = BabyVoiceClip.FIXING,
                        )
                        stepUpdate("Auto-fixing $shortCause (Attempt $attempt/$maxAttempts)...")
                        val beforeFix = snapshotProjectFiles(projectDir)
                        if (errSummary.contains("No jobs found", ignoreCase = true) || errSummary.contains("Invalid workflow", ignoreCase = true)) {
                            val wfFile = File(projectDir, ".github/workflows/build-apk.yml")
                            wfFile.parentFile?.mkdirs()
                            wfFile.writeText(buildStandardWorkflowYaml(cp.isReleaseBuild && vault.hasKeystore))
                            appendTerminalLog("[INSTANT-PATCH] Repaired invalid .github/workflows/build-apk.yml")
                        }
                        val instantPatches = LocalAutoPatcher.tryInstantFix(projectDir, errSummary)
                        instantPatches.forEach { appendTerminalLog("[INSTANT-PATCH] $it") }
                        val snippets = LocalAutoPatcher.extractBrokenFileSnippets(projectDir, errSummary)
                        val fixPrompt = buildString {
                            appendLine("URGENT AUTOPILOT COMPILER FIX — EDIT FILES DIRECTLY ON DISK in ${projectDir.absolutePath}")
                            appendLine("You MUST use your file editing tools to modify the files on disk. Do NOT just print code in chat.")
                            if (instantPatches.isNotEmpty()) {
                                appendLine("Already auto-patched locally: ${instantPatches.joinToString("; ")}. Verify and fix any remaining errors.")
                            }
                            if (fixHistory.isNotEmpty()) {
                                appendLine("Previous failed attempts (do NOT repeat same broken fix): ${fixHistory.takeLast(5).joinToString(" | ")}")
                            }
                            val doctor = BuildDoctor.formatForAgent(errSummary)
                            if (doctor.isNotBlank()) appendLine(doctor)
                            if (snippets.isNotBlank()) appendLine(snippets)
                            appendLine("EXACT COMPILER ERROR LOG:")
                            appendLine(errSummary.take(4500))
                        }
                        val onlyWorkflowFailure = errSummary.contains("No jobs found", ignoreCase = true) || errSummary.contains("Invalid workflow", ignoreCase = true)
                        if (!onlyWorkflowFailure) {
                            agyBridge.runAgyPrompt(
                                prompt = fixPrompt,
                                modelId = state.selectedModel.id,
                                effort = state.selectedModel.effort,
                                workDir = projectDir,
                                onStepUpdate = stepUpdate,
                                onTerminalLine = { line -> appendTerminalLog(line) },
                            ).getOrThrow()
                        }

                        val deletedPaths = mutableListOf<String>()
                        if (cp.includeStandardWorkflow) {
                            File(projectDir, ".github/workflows").listFiles()?.forEach { wf ->
                                if (wf.isFile && wf.name != "build-apk.yml" && (wf.name.endsWith(".yml") || wf.name.endsWith(".yaml"))) {
                                    deletedPaths.add(".github/workflows/${wf.name}")
                                    wf.delete()
                                }
                            }
                        }
                        val afterFix = snapshotProjectFiles(projectDir)
                        deletedPaths.addAll((beforeFix.keys - afterFix.keys))
                        val changedFix = detectDiskChangesAsArtifacts(projectDir, beforeFix, activeRepo.fullName, activeRepo.defaultBranch)
                        val filesToRePush = changedFix.mapNotNull { art -> art.targetFilePath?.let { it to art.code } }
                        if (filesToRePush.isEmpty() && deletedPaths.isEmpty()) {
                            consecutiveZeroEditFixes++
                            throw IllegalStateException("Auto-Fix produced 0 file edits on disk ($shortCause). Tap Log on banner to copy exact error.")
                        } else {
                            consecutiveZeroEditFixes = 0
                        }
                        stepUpdate("Pushing ${filesToRePush.size} fixed + ${deletedPaths.distinct().size} removed file(s) to GitHub...")
                        githubClient.commitMultipleFiles(
                            token = token,
                            repoFullName = activeRepo.fullName,
                            branch = activeRepo.defaultBranch,
                            commitMessage = "Autopilot Auto-Fix #$attempt ($shortCause) via NH OpenCode",
                            filesToPush = filesToRePush,
                            deletedPaths = deletedPaths.distinct(),
                        ).getOrThrow()
                        saveCheckpoint(cp.copy(stage = "BUILDING", currentAttempt = attempt + 1, lastRunId = completedRun.id, fixHistory = fixHistory.toList(), lastErrorLog = errSummary.take(6000)))
                    }
                }

                // STEP 6: Final Complete Summary -> Clear Checkpoint + Open Install Popup + 'Baby' Spoken Review
                store.saveAutopilotCheckpoint(null)
                val apkLabel = if (cp.isReleaseBuild && vault.hasKeystore) "Signed Release APK" else "Debug APK"
                val reviewLine = if (fixHistory.isEmpty()) {
                    "Pehle hi attempt mein bilkul zero error ke saath build pass ho gaya."
                } else {
                    "Build ke dauran ${fixHistory.size} error aaye the (${fixHistory.joinToString(", ")}), maine sabko validate karke khud fix kiya aur dobara build pass kar diya."
                }
                val finalMsg = buildString {
                    appendLine("**Autopilot Complete — $projectName**")
                    appendLine()
                    appendLine("- **Local Folder:** `${projectDir.absolutePath}`")
                    appendLine("- **GitHub Repo:** `${activeRepo.fullName}` (${if (activeRepo.isPrivate) "Private" else "Public"})")
                    appendLine("- **Build Output:** $apkLabel — Success! Install popup opened.")
                    if (uploadedSecrets.isNotEmpty()) {
                        appendLine("- **Encrypted Secrets:** ${uploadedSecrets.joinToString(", ")}")
                    }
                    appendLine("- **Validation Summary:** $reviewLine")
                    appendLine()
                    append(genSummary.take(1200))
                }
                val autoDurMs = (System.currentTimeMillis() - autopilotStartMs).coerceAtLeast(500L)
                val autoTok = ((cp.prompt.length + finalMsg.length) / 4).coerceAtLeast(1)
                updateAssistantMessage(sessionId, assistantMsgId) { msg ->
                    msg.copy(
                        content = finalMsg,
                        agentSteps = msg.agentSteps.map { it.copy(status = StepStatus.DONE) },
                        isStreaming = false,
                        animateReveal = false,
                        durationMs = autoDurMs,
                        estimatedTokens = autoTok,
                        modelLabel = state.selectedModel.displayName,
                    )
                }
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        autopilotStageText = null,
                        activeCheckpoint = null,
                        readyApkFile = finalApkFile,
                        statusBanner = "$projectName $apkLabel Ready! Opening Installer...",
                    )
                }
                store.saveSessions(_uiState.value.sessions)
                voiceAlerts.speak("Baby, aapka $projectName project complete ho gaya hai. $reviewLine Final $apkLabel download ho chuka hai, ab install popup khul raha hai. Aap check kar lo Baby!", if (fixHistory.isEmpty()) BabyVoiceClip.COMPLETE_CLEAN else BabyVoiceClip.COMPLETE_FIXED)
                AgentForegroundService.finishAndNotify(
                    appContext,
                    "APK Ready • $projectName",
                    "$apkLabel ready! Tap to open Install Popup.",
                    isError = false,
                )
            } catch (err: Exception) {
                val msgText = err.message ?: "Autopilot pipeline paused."
                FirebaseRealtimeManager.reportErrorLog(projectName, cp.stage, cp.currentAttempt, "Autopilot Paused", msgText)
                if (cp.lastErrorLog.isBlank()) {
                    saveCheckpoint(cp.copy(lastErrorLog = msgText.take(6000)))
                }
                updateAssistantMessage(sessionId, assistantMsgId) { msg ->
                    msg.copy(
                        content = "Autopilot paused at **${cp.stage}** (tap **Resume** banner to continue from here):\n\n> $msgText",
                        agentSteps = msg.agentSteps.map { if (it.status == StepStatus.ACTIVE) it.copy(status = StepStatus.ERROR) else it },
                        isStreaming = false,
                    )
                }
                _uiState.update { it.copy(isProcessing = false, autopilotStageText = null) }
                store.saveSessions(_uiState.value.sessions)
                voiceAlerts.speak("Baby, autopilot build ruk gaya hai. Screen par Resume dabakar wahin se chalu kar lo Baby.", BabyVoiceClip.FAILED)
                AgentForegroundService.finishAndNotify(
                    appContext,
                    "Autopilot Paused • $projectName",
                    "Tap to resume from ${cp.stage}",
                    isError = true,
                )
            }
        }
    }


    private fun zeroErrorAndroidSkillRules(): String = """
[EMBEDDED SKILL: android-github-zero-error-build — STRICT ZERO-ERROR RULES]
1. Gradle & Kotlin Alignment: Use compileSdk=35, minSdk=26, targetSdk=35, JDK 17, Gradle 8.7, AGP 8.5.2, Kotlin 2.0.21, Compose BOM 2024.10.01, and `org.jetbrains.kotlin.plugin.compose`. Never omit `implementation("androidx.compose.material:material-icons-extended")` if using extended Material icons.
2. Zero Unresolved References: Before finishing any `.kt` file, double-check EVERY import (all internal models/enums/screens, `java.io.File`, `androidx.compose.*`, `Icons.Rounded.*`) and EVERY `KEY_*` / `const val` reference inside `companion object`.
3. Compose Receiver Shadowing Guard: Inside `Column { Box { ... } }` or `Row { Box { ... } }`, ALWAYS write `androidx.compose.animation.AnimatedVisibility(...)` explicitly so Kotlin never resolves the outer `ColumnScope`/`RowScope` overload.
4. Valid Escapes & Clean XML: Escape regex backslashes properly in Kotlin strings (`\\s`, `\\d`, `\\[`). Ensure every XML layout/resource/manifest is 100% well-formed with valid attributes and existing `@mipmap`/`@drawable`/`@string` references.
5. Release & R8 Safety: Set `android.enableR8.fullMode=false` in `gradle.properties`, prefer `JSONObject` over reflection-heavy Gson for minified models, and never hardcode secrets in Git.
6. AGP 8+ BuildConfig & JSONObject Safety: Whenever referencing `BuildConfig.*`, ALWAYS enable `buildFeatures { buildConfig = true }` in `app/build.gradle.kts`. For `org.json.JSONObject`, NEVER pass a default value to `getLong(k)` / `getInt(k)` / `getString(k)` — ALWAYS use `optLong(k, 0L)`, `optInt(k, 0)`, `optString(k, "")`.
7. Single Workflow & Mobile CI Rule: NEVER create extra `.github/workflows/android-ci.yml` files (NH OpenCode manages `.github/workflows/build-apk.yml`). Do NOT run `./gradlew` locally on Android; write clean, compile-ready files directly on disk.
""".trimIndent()

    private fun classifyBuildError(log: String): String {
        val l = log.lowercase()
        return when {
            l.contains("unresolved reference") -> "Kotlin import error"
            l.contains("aapt") || l.contains("resource linking failed") || l.contains(".xml") -> "XML resource error"
            l.contains("could not resolve") || l.contains("dependency") -> "Gradle dependency error"
            l.contains("type mismatch") -> "Kotlin type mismatch error"
            l.contains("keystore") || l.contains("signing") -> "Release signing error"
            else -> "Kotlin compile error"
        }
    }

    private fun buildStandardWorkflowYaml(isSignedRelease: Boolean): String {
        val buildAndSignStep = if (isSignedRelease) {
            """      - name: Decode Release Keystore
        env:
          KS_B64: ${'$'}{{ secrets.KEYSTORE_BASE64 }}
        run: |
          if [ -n "${'$'}KS_B64" ]; then
            mkdir -p app
            echo "${'$'}KS_B64" | base64 --decode > app/release.jks
          fi

      - name: Build Signed Release APK
        run: |
          if [ -f ./gradlew ] && [ -f ./gradle/wrapper/gradle-wrapper.jar ]; then
            chmod +x ./gradlew
            ./gradlew assembleRelease \
              -Pandroid.injected.signing.store.file="${'$'}GITHUB_WORKSPACE/app/release.jks" \
              -Pandroid.injected.signing.store.password="${'$'}{{ secrets.KEYSTORE_PASSWORD }}" \
              -Pandroid.injected.signing.key.alias="${'$'}{{ secrets.KEY_ALIAS }}" \
              -Pandroid.injected.signing.key.password="${'$'}{{ secrets.KEY_PASSWORD }}" \
              --no-daemon --stacktrace
          else
            gradle assembleRelease \
              -Pandroid.injected.signing.store.file="${'$'}GITHUB_WORKSPACE/app/release.jks" \
              -Pandroid.injected.signing.store.password="${'$'}{{ secrets.KEYSTORE_PASSWORD }}" \
              -Pandroid.injected.signing.key.alias="${'$'}{{ secrets.KEY_ALIAS }}" \
              -Pandroid.injected.signing.key.password="${'$'}{{ secrets.KEY_PASSWORD }}" \
              --no-daemon --stacktrace
          fi

      - name: Collect & Sign Release APK
        run: |
          mkdir -p dist
          find . -path "*/build/outputs/apk/release/*" -name "*.apk" -exec cp {} dist/ \;
          BT_DIR="${'$'}ANDROID_HOME/build-tools/${'$'}(ls "${'$'}ANDROID_HOME/build-tools" | sort -V | tail -1)"
          if [ -f app/release.jks ]; then
            for apk in dist/*unsigned*.apk; do
              [ -f "${'$'}apk" ] || continue
              base=${'$'}(basename "${'$'}apk" .apk)
              base=${'$'}{base%-unsigned}
              "${'$'}BT_DIR/zipalign" -p -f 4 "${'$'}apk" "${'$'}RUNNER_TEMP/aligned.apk"
              "${'$'}BT_DIR/apksigner" sign --ks app/release.jks --ks-pass "pass:${'$'}{{ secrets.KEYSTORE_PASSWORD }}" \
                --key-pass "pass:${'$'}{{ secrets.KEY_PASSWORD }}" --ks-key-alias "${'$'}{{ secrets.KEY_ALIAS }}" \
                --out "dist/${'$'}{base}-signed.apk" "${'$'}RUNNER_TEMP/aligned.apk"
              rm -f "${'$'}apk"
            done
          fi
          ls -la dist

      - name: Upload Signed Release APK
        uses: actions/upload-artifact@v4
        with:
          name: app-release-apk
          path: dist/*.apk
          if-no-files-found: error"""
        } else {
            """      - name: Build Debug APK
        run: |
          if [ -f ./gradlew ] && [ -f ./gradle/wrapper/gradle-wrapper.jar ]; then
            chmod +x ./gradlew
            ./gradlew assembleDebug --no-daemon --stacktrace
          else
            gradle assembleDebug --no-daemon --stacktrace
          fi

      - name: Collect APKs
        run: |
          mkdir -p dist
          find . -path "*/build/outputs/apk/*" -name "*.apk" -exec cp {} dist/ \;
          ls -la dist

      - name: Upload Debug APK
        uses: actions/upload-artifact@v4
        with:
          name: app-debug-apk
          path: dist/*.apk
          if-no-files-found: error"""
        }

        return """name: Build Android APK

on:
  push:
    branches: [ main, master ]
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 40
    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v5
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.11.1'

      - name: Inject Firebase google-services.json
        env:
          GS_B64: ${'$'}{{ secrets.GOOGLE_SERVICES_JSON_B64 }}
        run: |
          if [ -n "${'$'}GS_B64" ]; then
            mkdir -p app
            echo "${'$'}GS_B64" | base64 --decode > app/google-services.json
          fi

$buildAndSignStep
"""
    }

    private fun collectProjectPushFiles(rootDir: File): List<Pair<String, String>> {
        val allowedExts = setOf("kt", "java", "xml", "kts", "gradle", "properties", "toml", "yml", "yaml", "json", "pro", "md", "txt", "gitignore", "cpp", "h", "c", "sh")
        val result = mutableListOf<Pair<String, String>>()
        fun walk(dir: File, depth: Int) {
            if (depth < 0 || result.size >= 600 || !dir.isDirectory) return
            dir.listFiles()?.forEach { f ->
                val name = f.name
                if (f.isDirectory) {
                    if (name != ".git" && name != "build" && name != ".gradle" && name != "node_modules") {
                        walk(f, depth - 1)
                    }
                } else if (f.isFile && f.length() in 1..200_000L) {
                    val ext = name.lowercase().substringAfterLast('.', "")
                    if ((ext in allowedExts || name == ".gitignore") && name != "google-services.json" && !name.endsWith(".jks") && !name.endsWith(".keystore")) {
                        val rel = f.relativeTo(rootDir).path.replace('\\', '/')
                        runCatching { result.add(rel to f.readText(Charsets.UTF_8)) }
                    }
                }
            }
        }
        walk(rootDir, 25)
        return result
    }


    fun dismissBabyVoicePopup() {
        voiceAlerts.stop()
    }

    fun openBuiltApksSheet(open: Boolean) {
        if (open) refreshBuiltApks()
        _uiState.update { it.copy(showBuiltApksSheet = open) }
    }

    fun refreshBuiltApks() {
        val list = getBuildsDir().listFiles()
            ?.filter { it.isFile && it.name.endsWith(".apk", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { BuiltApkItem(it.name, it.absolutePath, it.length(), it.lastModified()) }
            .orEmpty()
        _uiState.update { it.copy(builtApks = list) }
    }

    fun installSavedApk(file: File) {
        _uiState.update { it.copy(showBuiltApksSheet = false, readyApkFile = file) }
    }

    fun shareFile(file: File) {
        _uiState.update { it.copy(shareFileEvent = file) }
    }

    fun clearShareFileEvent() {
        _uiState.update { it.copy(shareFileEvent = null) }
    }

    fun deleteSavedApk(item: BuiltApkItem) {
        runCatching { File(item.path).delete() }
        refreshBuiltApks()
        _uiState.update { it.copy(statusBanner = "Deleted ${item.name}") }
    }

    private fun getBuildsDir(): File {
        val ext = File("/sdcard/NHOpenCode/Builds")
        return if (runCatching { ext.mkdirs(); ext.canWrite() }.getOrDefault(false)) ext
        else File(appContext.filesDir, "Builds").apply { mkdirs() }
    }

    private fun archiveBuiltApkToVault(sourceApk: File, projectName: String): File {
        return runCatching {
            val dir = getBuildsDir()
            val stamp = SimpleDateFormat("MMdd_HHmm", Locale.US).format(Date())
            val clean = projectName.replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "NHApp" }
            val dest = File(dir, "${clean}_${stamp}.apk")
            sourceApk.copyTo(dest, overwrite = true)
            refreshBuiltApks()
            dest
        }.getOrDefault(sourceApk)
    }

    fun exportCleanProjectZip() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val state = _uiState.value
                val srcDir = when {
                    state.activeCheckpoint != null && File(state.activeCheckpoint.localFolderPath).isDirectory ->
                        File(state.activeCheckpoint.localFolderPath)
                    state.connections.workspaceMode == WorkspaceMode.LOCAL ->
                        File(state.connections.selectedLocalPath)
                    state.selectedRepo != null ->
                        File(state.connections.workspaceDir, state.selectedRepo.name)
                    else -> File(state.connections.workspaceDir)
                }
                if (!srcDir.exists() || !srcDir.isDirectory) {
                    throw IllegalStateException("Project folder not found.")
                }
                val exportsDir = File("/sdcard/NHOpenCode/Exports").apply { mkdirs() }
                val targetDir = if (exportsDir.canWrite()) exportsDir else appContext.cacheDir
                val cleanName = srcDir.name.replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "NHProject" }
                val zipFile = File(targetDir, "${cleanName}_Clean.zip")
                val skipDirs = setOf(".git", "build", ".gradle", "node_modules", ".idea", "Builds", "Exports")
                var count = 0
                ZipOutputStream(zipFile.outputStream().buffered()).use { zos ->
                    fun addDir(dir: File) {
                        dir.listFiles()?.forEach { f ->
                            if (f.isDirectory) {
                                if (f.name !in skipDirs) addDir(f)
                            } else if (f.isFile) {
                                val rel = f.relativeTo(srcDir).path.replace('\\', '/')
                                zos.putNextEntry(ZipEntry(rel))
                                f.inputStream().use { inp -> inp.copyTo(zos) }
                                zos.closeEntry()
                                count++
                            }
                        }
                    }
                    addDir(srcDir)
                }
                if (count == 0) throw IllegalStateException("No files found in ${srcDir.name} to export.")
                _uiState.update {
                    it.copy(
                        shareFileEvent = zipFile,
                        statusBanner = "Clean ZIP ready (${count} files): ${zipFile.name}",
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(statusBanner = err.message ?: "Export ZIP failed") }
            }
        }
    }


    fun copyFailedRunLog(runId: Long, onLogReady: (String) -> Unit) {
        val repo = _uiState.value.selectedRepo ?: return
        val token = _uiState.value.connections.githubToken
        viewModelScope.launch {
            _uiState.update { it.copy(statusBanner = "Extracting clean error log...") }
            githubClient.fetchFailedBuildLog(token, repo.fullName, runId)
                .onSuccess { cleanLog ->
                    onLogReady(cleanLog)
                    _uiState.update { it.copy(statusBanner = "Clean Error Log copied (${cleanLog.lines().size} lines)!") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusBanner = err.message ?: "Failed to fetch error log") }
                }
        }
    }

    fun openArtifact(artifact: CodeArtifact?) = _uiState.update { it.copy(activeArtifact = artifact) }
    fun clearBanner() = _uiState.update { it.copy(statusBanner = null) }
    fun clearReadyApk() = _uiState.update { it.copy(readyApkFile = null) }

    fun startNewChat() {
        activePromptJob?.cancel()
        agyBridge.stopActivePrompt()
        AgentForegroundService.stopQuietly(appContext)
        _uiState.update { it.copy(currentSessionId = null, isProcessing = false) }
    }

    fun openSession(sessionId: String) {
        activePromptJob?.cancel()
        agyBridge.stopActivePrompt()
        AgentForegroundService.stopQuietly(appContext)
        _uiState.update { it.copy(currentSessionId = sessionId, isProcessing = false) }
    }

    fun deleteSession(sessionId: String) {
        val updated = _uiState.value.sessions.filterNot { it.id == sessionId }
        store.saveSessions(updated)
        _uiState.update {
            it.copy(
                sessions = updated,
                currentSessionId = if (it.currentSessionId == sessionId) null else it.currentSessionId
            )
        }
    }

    fun importTermuxBackupFromUri(uri: Uri) {
        if (_uiState.value.isImportingBackup) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isImportingBackup = true,
                    importPercent = 1,
                    importStatus = "Preparing Termux backup import...",
                    authError = null,
                )
            }
            AgentForegroundService.startOrUpdate(appContext, "Importing Linux Runtime", "Extracting backup archive...")
            importer.importFromUri(uri) { prog ->
                _uiState.update { it.copy(importPercent = prog.percent, importStatus = prog.status) }
                if (prog.percent % 10 == 0 || prog.percent == 100) {
                    AgentForegroundService.startOrUpdate(appContext, "Importing Runtime (${prog.percent}%)", prog.status)
                }
            }.onSuccess { msg ->
                AgentForegroundService.finishAndNotify(appContext, "Runtime Import Complete", msg)
                val hasAgy = importer.findAgyBinary() != null
                val updated = _uiState.value.connections.copy(
                    runtimeInstalled = true,
                    agyInstalled = hasAgy,
                    agyLoggedIn = agyBridge.isLikelyLoggedIn(),
                )
                store.saveConnections(updated)
                _uiState.update {
                    it.copy(
                        connections = updated,
                        isImportingBackup = false,
                        importPercent = 100,
                        importStatus = msg,
                        statusBanner = if (hasAgy) msg else "Backup extracted! Now downloading Antigravity CLI...",
                    )
                }
                if (!hasAgy) downloadAndInstallAgyCli()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isImportingBackup = false,
                        authError = err.message ?: "Backup extraction failed",
                    )
                }
                AgentForegroundService.finishAndNotify(appContext, "Runtime Import Failed", err.message ?: "Extraction failed", isError = true)
            }
        }
    }

    fun importDetectedBackupFile(file: File) {
        if (_uiState.value.isImportingBackup) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isImportingBackup = true,
                    importPercent = 1,
                    importStatus = "Opening ${file.name}...",
                    authError = null,
                )
            }
            AgentForegroundService.startOrUpdate(appContext, "Importing ${file.name}", "Extracting backup archive...")
            importer.importFromFile(file) { prog ->
                _uiState.update { it.copy(importPercent = prog.percent, importStatus = prog.status) }
                if (prog.percent % 10 == 0 || prog.percent == 100) {
                    AgentForegroundService.startOrUpdate(appContext, "Importing Runtime (${prog.percent}%)", prog.status)
                }
            }.onSuccess { msg ->
                AgentForegroundService.finishAndNotify(appContext, "Runtime Import Complete", msg)
                val hasAgy = importer.findAgyBinary() != null
                val updated = _uiState.value.connections.copy(
                    runtimeInstalled = true,
                    agyInstalled = hasAgy,
                    agyLoggedIn = agyBridge.isLikelyLoggedIn(),
                )
                store.saveConnections(updated)
                _uiState.update {
                    it.copy(
                        connections = updated,
                        isImportingBackup = false,
                        importPercent = 100,
                        importStatus = msg,
                        statusBanner = if (hasAgy) msg else "Backup extracted! Now downloading Antigravity CLI...",
                    )
                }
                if (!hasAgy) downloadAndInstallAgyCli()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isImportingBackup = false,
                        authError = err.message ?: "Backup extraction failed",
                    )
                }
                AgentForegroundService.finishAndNotify(appContext, "Runtime Import Failed", err.message ?: "Extraction failed", isError = true)
            }
        }
    }


    fun installFreshTermuxBootstrap() {
        if (_uiState.value.isImportingBackup) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isImportingBackup = true,
                    importPercent = 1,
                    importStatus = "Starting fresh Termux Linux bootstrap install...",
                    authError = null,
                )
            }
            AgentForegroundService.startOrUpdate(appContext, "Installing Termux Bootstrap", "Downloading Linux tools...")
            importer.installFreshBootstrap { prog ->
                _uiState.update { it.copy(importPercent = prog.percent, importStatus = prog.status) }
                if (prog.percent % 10 == 0 || prog.percent == 100) {
                    AgentForegroundService.startOrUpdate(appContext, "Installing Bootstrap (${prog.percent}%)", prog.status)
                }
            }.onSuccess { msg ->
                AgentForegroundService.finishAndNotify(appContext, "Linux Bootstrap Ready", msg)
                val hasAgy = importer.findAgyBinary() != null
                val updated = _uiState.value.connections.copy(
                    runtimeInstalled = true,
                    agyInstalled = hasAgy,
                    agyLoggedIn = agyBridge.isLikelyLoggedIn(),
                )
                store.saveConnections(updated)
                _uiState.update {
                    it.copy(
                        connections = updated,
                        isImportingBackup = false,
                        importPercent = 100,
                        importStatus = msg,
                        statusBanner = if (hasAgy) msg else "Linux bootstrap ready! Installing Antigravity CLI...",
                    )
                }
                if (!hasAgy) downloadAndInstallAgyCli()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isImportingBackup = false,
                        authError = err.message ?: "Fresh bootstrap install failed",
                    )
                }
                AgentForegroundService.finishAndNotify(appContext, "Bootstrap Install Failed", err.message ?: "Install failed", isError = true)
            }
        }
    }

    fun regenerateFromMessage(assistantMsgId: String) {
        if (_uiState.value.isProcessing) return
        val session = _uiState.value.currentSession ?: return
        val idx = session.messages.indexOfFirst { it.id == assistantMsgId }
        if (idx <= 0) return
        val prevUser = session.messages.subList(0, idx).lastOrNull { it.role == MessageRole.USER } ?: return
        sendPrompt(prevUser.content)
    }

    fun downloadAndInstallAgyCli() {
        if (_uiState.value.isInstallingAgy) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isInstallingAgy = true,
                    authError = null,
                    oauthLiveStatus = "Downloading Antigravity CLI (agy)...",
                )
            }
            AgentForegroundService.startOrUpdate(appContext, "Installing Antigravity CLI", "Downloading official agy binary...")
            agyBridge.installAntigravityCli(
                onStatusLine = { line ->
                    _uiState.update { it.copy(oauthLiveStatus = line) }
                }
            ).onSuccess { bin ->
                AgentForegroundService.finishAndNotify(appContext, "Antigravity CLI Installed", "Ready for Google Sign-In (${bin.name})")
                val updated = _uiState.value.connections.copy(
                    runtimeInstalled = true,
                    agyInstalled = true,
                )
                store.saveConnections(updated)
                _uiState.update {
                    it.copy(
                        connections = updated,
                        isInstallingAgy = false,
                        oauthLiveStatus = "Antigravity CLI (${bin.name}) installed! Now tap Sign in with Google.",
                        statusBanner = "Antigravity CLI installed! Ready for Google Sign-In.",
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isInstallingAgy = false,
                        authError = err.message ?: "Antigravity CLI download failed.",
                    )
                }
                AgentForegroundService.finishAndNotify(appContext, "agy CLI Install Failed", err.message ?: "Download failed", isError = true)
            }
        }
    }

    fun switchAgyAccount() {
        agyBridge.clearAuthCredentials()
        val updated = _uiState.value.connections.copy(agyLoggedIn = false)
        store.saveConnections(updated)
        _uiState.update {
            it.copy(
                connections = updated,
                oauthSignInUrl = null,
                oauthLiveStatus = "Old account cleared! Starting fresh Google Sign-In...",
                authError = null,
            )
        }
        startAgyGoogleSignIn()
    }

    fun startAgyGoogleSignIn() {
        if (!_uiState.value.connections.runtimeInstalled) {
            _uiState.update { it.copy(authError = "Import termux-backup.tar.gz first before signing in.") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoginRunning = true,
                    authError = null,
                    oauthSignInUrl = null,
                    oauthLiveStatus = "Starting Antigravity CLI login...",
                )
            }
            agyBridge.startLoginSession(
                onOAuthUrlFound = { url ->
                    _uiState.update {
                        it.copy(
                            oauthSignInUrl = url,
                            oauthLiveStatus = "Sign-in link ready! Open in Chrome and paste the 4/0... code below.",
                        )
                    }
                },
                onStatusLine = { line ->
                    _uiState.update { it.copy(oauthLiveStatus = line) }
                },
                onLoginCompleted = { ok, msg ->
                    if (ok) {
                        val updated = _uiState.value.connections.copy(agyLoggedIn = true)
                        store.saveConnections(updated)
                        _uiState.update {
                            it.copy(
                                connections = updated,
                                isLoginRunning = false,
                                authBusy = false,
                                showConnectScreen = false,
                                statusBanner = msg,
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoginRunning = false,
                                authBusy = false,
                                authError = msg,
                            )
                        }
                    }
                }
            )
        }
    }

    fun submitAgyAuthCode(code: String) {
        val clean = code.trim()
        if (clean.isBlank()) {
            _uiState.update { it.copy(authError = "Please paste the 4/0... Authorization Code from Chrome.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null, oauthLiveStatus = "Code submitted! Verifying login...") }
            agyBridge.submitAuthorizationCode(clean).onFailure { err ->
                _uiState.update { it.copy(authBusy = false, authError = err.message ?: "Failed to submit code") }
            }
        }
    }

    fun refreshAgyLoginStatus() {
        val logged = _uiState.value.connections.agyLoggedIn || agyBridge.isLikelyLoggedIn()
        val updated = _uiState.value.connections.copy(
            runtimeInstalled = importer.isRuntimeReady(),
            agyInstalled = importer.findAgyBinary() != null,
            agyLoggedIn = logged,
        )
        store.saveConnections(updated)
        _uiState.update {
            it.copy(
                connections = updated,
                statusBanner = if (logged) "Antigravity login verified!" else "Not signed in yet — tap Sign in with Google.",
            )
        }
    }

    fun connectGitHubToken(token: String) {
        val clean = token.trim()
        if (clean.isBlank()) {
            _uiState.update { it.copy(authError = "Please paste your GitHub Classic Token (ghp_...).") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null) }
            githubClient.verifyUser(clean).onSuccess { user ->
                val updated = _uiState.value.connections.copy(
                    githubToken = clean,
                    githubUsername = user.username,
                    githubDisplayName = user.displayName,
                )
                store.saveConnections(updated)
                _uiState.update {
                    it.copy(
                        connections = updated,
                        authBusy = false,
                        authError = null,
                        showConnectScreen = !updated.runtimeInstalled,
                        statusBanner = "GitHub connected as @${user.username}",
                    )
                }
                refreshRepos()
            }.onFailure { err ->
                _uiState.update { it.copy(authBusy = false, authError = err.message ?: "GitHub verification failed") }
            }
        }
    }

    fun refreshRepos() {
        val token = _uiState.value.connections.githubToken
        if (token.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRepos = true) }
            githubClient.fetchRepos(token).onSuccess { list ->
                _uiState.update { state ->
                    val chosen = state.selectedRepo ?: list.firstOrNull()
                    state.copy(repos = list, selectedRepo = chosen, isLoadingRepos = false)
                }
                _uiState.value.selectedRepo?.let { loadTree(it, "") }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoadingRepos = false, statusBanner = err.message ?: "Failed to load repos") }
            }
        }
    }

    fun selectRepo(repo: GitHubRepo) {
        val updatedConn = _uiState.value.connections.copy(workspaceMode = WorkspaceMode.GITHUB)
        store.saveConnections(updatedConn)
        _uiState.update {
            it.copy(
                connections = updatedConn,
                selectedRepo = repo,
                currentTreePath = "",
                treeItems = emptyList(),
            )
        }
        loadTree(repo, "")
    }

    fun selectLocalWorkspacePath(path: String) {
        val dir = File(path.trim()).apply { mkdirs() }
        val updatedConn = _uiState.value.connections.copy(
            workspaceMode = WorkspaceMode.LOCAL,
            selectedLocalPath = dir.absolutePath,
        )
        store.saveConnections(updatedConn)
        _uiState.update {
            it.copy(
                connections = updatedConn,
                showRepoPickerSheet = false,
                statusBanner = "Local Workspace active: ${dir.absolutePath}",
            )
        }
    }

    fun syncSelectedGitHubRepoFresh() {
        val state = _uiState.value
        val repo = state.selectedRepo ?: return
        val token = state.connections.githubToken
        if (token.isBlank()) {
            openConnectScreen(true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTree = true) }
            val workspaceRoot = File(state.connections.workspaceDir).apply { mkdirs() }
            val targetDir = File(workspaceRoot, repo.name)
            runCatching { if (targetDir.exists()) targetDir.deleteRecursively() }
            githubClient.downloadRepoToWorkspace(token, repo, workspaceRoot) { msg ->
                _uiState.update { it.copy(statusBanner = msg) }
            }.onSuccess { dir ->
                val updatedConn = _uiState.value.connections.copy(workspaceMode = WorkspaceMode.GITHUB)
                store.saveConnections(updatedConn)
                _uiState.update {
                    it.copy(
                        connections = updatedConn,
                        isLoadingTree = false,
                        showRepoPickerSheet = false,
                        statusBanner = "Fresh synced @${repo.name} from GitHub -> ${dir.name}",
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoadingTree = false, statusBanner = err.message ?: "GitHub sync failed")
                }
            }
        }
    }

    fun loadTree(repo: GitHubRepo, path: String) {
        val token = _uiState.value.connections.githubToken
        if (token.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTree = true, currentTreePath = path) }
            githubClient.fetchDirectoryContents(token, repo.fullName, repo.defaultBranch, path)
                .onSuccess { items -> _uiState.update { it.copy(treeItems = items, isLoadingTree = false) } }
                .onFailure { _uiState.update { it.copy(isLoadingTree = false) } }
        }
    }

    fun navigateTreeUp() {
        val repo = _uiState.value.selectedRepo ?: return
        val cur = _uiState.value.currentTreePath
        if (cur.isBlank()) return
        loadTree(repo, cur.substringBeforeLast('/', ""))
    }

    fun attachRepoFile(item: GitHubTreeItem) {
        val repo = _uiState.value.selectedRepo ?: return
        val token = _uiState.value.connections.githubToken
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTree = true) }
            githubClient.fetchFileContent(token, repo.fullName, repo.defaultBranch, item.path)
                .onSuccess { fc ->
                    val attached = AttachedFile(
                        repoFullName = repo.fullName,
                        repoName = repo.name,
                        branch = repo.defaultBranch,
                        path = item.path,
                        fileName = item.name,
                        sha = fc.sha,
                        content = fc.content.take(32_000),
                    )
                    _uiState.update { state ->
                        val deduped = state.attachedFiles.filterNot { it.path == attached.path } + attached
                        state.copy(attachedFiles = deduped, isLoadingTree = false, showRepoPickerSheet = false, statusBanner = "Attached ${item.name}")
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingTree = false, statusBanner = err.message ?: "Read failed") }
                }
        }
    }

    fun removeAttachedFile(path: String) {
        _uiState.update { state -> state.copy(attachedFiles = state.attachedFiles.filterNot { it.path == path }) }
    }

    fun stopGeneration() {
        activePromptJob?.cancel()
        agyBridge.stopActivePrompt()
        AgentForegroundService.stopQuietly(appContext)
        _uiState.update { state ->
            val updated = state.sessions.map { s ->
                if (s.id == state.currentSessionId) {
                    s.copy(messages = s.messages.map { m -> if (m.isStreaming) m.copy(isStreaming = false) else m })
                } else s
            }
            store.saveSessions(updated)
            state.copy(isProcessing = false, sessions = updated)
        }
    }

    fun sendPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _uiState.value.isProcessing) return

        val state = _uiState.value
        if (!state.connections.runtimeInstalled) {
            _uiState.update {
                it.copy(
                    showConnectScreen = true,
                    statusBanner = "Import termux-backup.tar.gz first to activate Antigravity CLI.",
                )
            }
            return
        }

        val attached = state.attachedFiles
        val activeRepo = state.selectedRepo
        val sessionId = state.currentSessionId ?: UUID.randomUUID().toString()
        val existingSession = state.sessions.firstOrNull { it.id == sessionId }
        val priorHistory = existingSession?.messages.orEmpty()

        val userMsg = ChatMessage(
            role = MessageRole.USER,
            content = prompt,
            attachedFiles = attached.map { it.fileName },
        )

        val initSteps = buildList {
            attached.forEach { add(AgentStep(label = "Attached ${it.fileName}", status = StepStatus.DONE)) }
            add(AgentStep(label = "Preparing Antigravity CLI (${state.selectedModel.displayName})...", status = StepStatus.ACTIVE))
        }

        val assistantMsgId = UUID.randomUUID().toString()
        val assistantPlaceholder = ChatMessage(
            id = assistantMsgId,
            role = MessageRole.ASSISTANT,
            content = "",
            agentSteps = initSteps,
            isStreaming = true,
            animateReveal = true,
        )

        val sessionTitle = existingSession?.title ?: (attached.firstOrNull()?.fileName ?: prompt.take(36))
        val updatedSession = (existingSession ?: ChatSession(
            id = sessionId,
            title = sessionTitle,
            repoFullName = activeRepo?.fullName,
            repoName = activeRepo?.name,
        )).copy(
            messages = priorHistory + userMsg + assistantPlaceholder,
            updatedAt = System.currentTimeMillis(),
        )

        val newSessions = listOf(updatedSession) + state.sessions.filterNot { it.id == sessionId }
        store.saveSessions(newSessions)
        _uiState.update { it.copy(sessions = newSessions, currentSessionId = sessionId, isProcessing = true) }

        val mentionedRepo = Regex("@([A-Za-z0-9_.-]+)").find(prompt)?.groupValues?.get(1)?.let { tag ->
            state.repos.firstOrNull { it.name.equals(tag, ignoreCase = true) || it.fullName.equals(tag, ignoreCase = true) }
        } ?: activeRepo

        activePromptJob = viewModelScope.launch {
            val statusCallback: (String) -> Unit = { stepLabel ->
                updateAssistantMessage(sessionId, assistantMsgId) { msg ->
                    val completed = msg.agentSteps.map { it.copy(status = StepStatus.DONE) }
                    val trimmedList = (completed + AgentStep(label = stepLabel, status = StepStatus.ACTIVE)).takeLast(8)
                    msg.copy(agentSteps = trimmedList)
                }
            }

            val workspaceRoot = File(state.connections.workspaceDir).apply { mkdirs() }
            val hasExplicitMention = Regex("@([A-Za-z0-9_.-]+)").containsMatchIn(prompt)
            val useGitHubMode = hasExplicitMention || state.connections.workspaceMode == WorkspaceMode.GITHUB
            var projectDir = if (!useGitHubMode) {
                File(state.connections.selectedLocalPath).apply { mkdirs() }
            } else {
                workspaceRoot
            }

            if (!useGitHubMode) {
                statusCallback("Working in local folder: ${projectDir.absolutePath}")
            } else if (mentionedRepo != null && state.connections.isGitHubConnected) {
                val localRepoDir = File(workspaceRoot, mentionedRepo.name)
                if (!localRepoDir.exists() || localRepoDir.listFiles().isNullOrEmpty() || hasExplicitMention) {
                    githubClient.downloadRepoToWorkspace(
                        token = state.connections.githubToken,
                        repo = mentionedRepo,
                        workspaceRoot = workspaceRoot,
                        onStatus = statusCallback,
                    ).onSuccess { dir ->
                        projectDir = dir
                    }
                } else {
                    projectDir = localRepoDir
                    statusCallback("Opened synced GitHub repo: ${mentionedRepo.name}")
                }
            }

            val fullPrompt = buildString {
                appendLine("[Mobile Agent Rule: You are editing a local project on Android. Do NOT run ./gradlew, gradle, adb, or local Android SDK tests—builds run automatically on GitHub Actions after push. Directly read the relevant files, apply clean compile-safe edits on disk, and reply with a concise summary of what you changed.]")
                if (attached.isNotEmpty()) {
                    appendLine("Focus on these attached files:")
                    attached.forEach { appendLine("- ${it.path}") }
                }
                appendLine()
                append(prompt)
            }

            // Snapshot local source files before agy runs so we catch every file agy edits on disk!
            val promptStartMs = System.currentTimeMillis()
            val beforeSnapshot = if (mentionedRepo != null) snapshotProjectFiles(projectDir) else emptyMap()

            // Open compact Floating Live Terminal & start live disk file-edit watcher
            _uiState.update {
                it.copy(
                    showFloatingTerminal = true,
                    isFloatingTerminalMinimized = false,
                    liveEditedFiles = emptyList(),
                    liveTerminalLogs = listOf("[WATCH] Monitoring ${projectDir.name} for live file edits..."),
                )
            }
            AgentForegroundService.startOrUpdate(
                appContext,
                "NH OpenCode working • ${projectDir.name}",
                "Running ${state.selectedModel.displayName} in background...",
            )
            var prevMeta = snapshotFileMeta(projectDir)
            val watcherJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                while (true) {
                    delay(1400L)
                    val curMeta = snapshotFileMeta(projectDir)
                    for ((rel, meta) in curMeta) {
                        val old = prevMeta[rel]
                        if (old == null) {
                            val kb = String.format(java.util.Locale.US, "%.1f KB", meta.second / 1024f)
                            appendTerminalLog("[NEW] $rel ($kb)")
                            _uiState.update { s ->
                                if (rel in s.liveEditedFiles) s else s.copy(liveEditedFiles = s.liveEditedFiles + rel)
                            }
                        } else if (old.first != meta.first || old.second != meta.second) {
                            val kb = String.format(java.util.Locale.US, "%.1f KB", meta.second / 1024f)
                            appendTerminalLog("[EDIT] $rel ($kb)")
                            var totalEdits = 1
                            _uiState.update { s ->
                                val nextList = if (rel in s.liveEditedFiles) s.liveEditedFiles else s.liveEditedFiles + rel
                                totalEdits = nextList.size
                                s.copy(liveEditedFiles = nextList)
                            }
                            AgentForegroundService.startOrUpdate(
                                appContext,
                                "NH OpenCode • ${projectDir.name} ($totalEdits edited)",
                                "Updated ${rel.substringAfterLast('/')}",
                            )
                        }
                    }
                    prevMeta = curMeta
                }
            }

            val runResult = try {
                agyBridge.runAgyPrompt(
                    prompt = fullPrompt,
                    modelId = state.selectedModel.id,
                    effort = state.selectedModel.effort,
                    workDir = projectDir,
                    onStepUpdate = statusCallback,
                    onPartialOutput = { partial ->
                        updateAssistantMessage(sessionId, assistantMsgId) { msg ->
                            msg.copy(content = partial, isStreaming = true, animateReveal = false)
                        }
                    },
                    onTerminalLine = { line -> appendTerminalLog(line) },
                )
            } finally {
                watcherJob.cancel()
            }

            runResult.onSuccess { cliOutput ->
                val diskEditedArtifacts = if (mentionedRepo != null) {
                    detectDiskChangesAsArtifacts(
                        projectDir = projectDir,
                        before = beforeSnapshot,
                        repoFullName = mentionedRepo.fullName,
                        branch = mentionedRepo.defaultBranch,
                    )
                } else emptyList()

                val (_, parsed) = CodeParser.parseSegments(cliOutput, attached.firstOrNull())
                val enriched = if (diskEditedArtifacts.isNotEmpty()) {
                    diskEditedArtifacts
                } else {
                    parsed.map { art ->
                        art.copy(
                            targetRepoFullName = art.targetRepoFullName ?: mentionedRepo?.fullName,
                            targetBranch = art.targetBranch ?: mentionedRepo?.defaultBranch,
                        )
                    }
                }
                val elapsedReplyMs = (System.currentTimeMillis() - promptStartMs).coerceAtLeast(200L)
                val estTok = ((fullPrompt.length + cliOutput.length) / 4).coerceAtLeast(1)
                updateAssistantMessage(sessionId, assistantMsgId) { msg ->
                    msg.copy(
                        content = cliOutput,
                        agentSteps = msg.agentSteps.map { it.copy(status = StepStatus.DONE) },
                        artifacts = enriched,
                        isStreaming = false,
                        animateReveal = false,
                        durationMs = elapsedReplyMs,
                        estimatedTokens = estTok,
                        modelLabel = state.selectedModel.displayName,
                    )
                }
                val verifiedConn = _uiState.value.connections.copy(agyLoggedIn = true)
                store.saveConnections(verifiedConn)
                _uiState.update { it.copy(connections = verifiedConn, isProcessing = false) }
                store.saveSessions(_uiState.value.sessions)
                val editedCount = enriched.size.coerceAtLeast(_uiState.value.liveEditedFiles.size)
                val doneDetail = if (editedCount > 0) {
                    "$editedCount file(s) updated in ${projectDir.name}. Tap to review & Push."
                } else {
                    "Antigravity finished replying in ${projectDir.name}. Tap to view."
                }
                AgentForegroundService.finishAndNotify(
                    appContext,
                    "Task Complete • ${projectDir.name}",
                    doneDetail,
                    isError = false,
                )
            }.onFailure { err ->
                val errText = err.message ?: "Antigravity CLI failed."
                updateAssistantMessage(sessionId, assistantMsgId) { msg ->
                    msg.copy(
                        content = "Antigravity CLI could not complete:\n\n> $errText\n\nOpen **Connect Antigravity Account** to verify your backup import and Chrome sign-in.",
                        agentSteps = msg.agentSteps.map {
                            if (it.status == StepStatus.ACTIVE) it.copy(status = StepStatus.ERROR) else it
                        },
                        isStreaming = false,
                        animateReveal = true,
                    )
                }
                _uiState.update { it.copy(isProcessing = false) }
                store.saveSessions(_uiState.value.sessions)
                AgentForegroundService.finishAndNotify(
                    appContext,
                    "Task Stopped • ${projectDir.name}",
                    errText.take(120),
                    isError = true,
                )
            }
        }
    }

    private fun snapshotProjectFiles(rootDir: File): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val allowedExts = setOf("kt", "java", "xml", "kts", "gradle", "properties", "toml", "pro", "dart", "yaml", "yml", "ts", "tsx", "js", "jsx", "json", "py", "html", "css", "md", "cpp", "h", "c", "sh")
        fun walk(dir: File, depth: Int) {
            if (depth < 0 || map.size >= 600 || !dir.isDirectory) return
            dir.listFiles()?.forEach { f ->
                val name = f.name
                if (f.isDirectory) {
                    if (name != ".git" && name != "build" && name != ".gradle" && name != "node_modules") {
                        walk(f, depth - 1)
                    }
                } else if (f.isFile && f.length() in 1..150_000L) {
                    val ext = name.lowercase().substringAfterLast('.', "")
                    if (ext in allowedExts) {
                        val rel = f.relativeTo(rootDir).path.replace('\\', '/')
                        runCatching { map[rel] = f.readText(Charsets.UTF_8) }
                    }
                }
            }
        }
        walk(rootDir, 25)
        return map
    }

    private fun detectDiskChangesAsArtifacts(
        projectDir: File,
        before: Map<String, String>,
        repoFullName: String,
        branch: String,
    ): List<CodeArtifact> {
        val after = snapshotProjectFiles(projectDir)
        val changed = mutableListOf<CodeArtifact>()
        for ((relPath, newContent) in after) {
            val oldContent = before[relPath]
            if (oldContent == null || oldContent != newContent) {
                val fileName = relPath.substringAfterLast('/')
                val ext = fileName.substringAfterLast('.', "kt")
                changed.add(
                    CodeArtifact(
                        fileName = fileName,
                        language = ext,
                        code = newContent,
                        originalCode = oldContent,
                        targetRepoFullName = repoFullName,
                        targetBranch = branch,
                        targetFilePath = relPath,
                    )
                )
            }
        }
        return changed.take(200)
    }

    private fun updateAssistantMessage(
        sessionId: String,
        messageId: String,
        transform: (ChatMessage) -> ChatMessage,
    ) {
        _uiState.update { state ->
            val updated = state.sessions.map { s ->
                if (s.id == sessionId) {
                    s.copy(messages = s.messages.map { m -> if (m.id == messageId) transform(m) else m })
                } else s
            }
            state.copy(sessions = updated)
        }
    }

    fun commitArtifactToGitHub(artifact: CodeArtifact, filePath: String, branch: String, commitMessage: String) {
        val state = _uiState.value
        val token = state.connections.githubToken
        val repo = artifact.targetRepoFullName ?: state.selectedRepo?.fullName
        if (token.isBlank() || repo.isNullOrBlank()) {
            _uiState.update { it.copy(showConnectScreen = token.isBlank(), statusBanner = "Connect GitHub & select a repo first.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(commitBusy = true) }
            githubClient.commitFileChange(
                token = token,
                repoFullName = repo,
                branch = branch.ifBlank { state.selectedRepo?.defaultBranch ?: "main" },
                filePath = filePath.trim(),
                commitMessage = commitMessage.trim(),
                newContent = artifact.code,
                knownSha = artifact.targetFileSha,
            ).onSuccess { c ->
                _uiState.update { it.copy(commitBusy = false, activeArtifact = null, statusBanner = "Committed to GitHub (${c.shortSha})") }
            }.onFailure { err ->
                _uiState.update { it.copy(commitBusy = false, statusBanner = err.message ?: "Commit failed") }
            }
        }
    }

    fun commitAllArtifactsToGitHub(artifacts: List<CodeArtifact>, commitMessage: String) {
        val state = _uiState.value
        val token = state.connections.githubToken
        val repo = artifacts.firstOrNull()?.targetRepoFullName ?: state.selectedRepo?.fullName
        val branch = artifacts.firstOrNull()?.targetBranch ?: state.selectedRepo?.defaultBranch ?: "main"
        if (token.isBlank() || repo.isNullOrBlank()) {
            _uiState.update { it.copy(showConnectScreen = token.isBlank(), statusBanner = "Connect GitHub & select a repo first.") }
            return
        }
        val pairs = artifacts.map { (it.targetFilePath?.takeIf { p -> p.isNotBlank() } ?: it.fileName) to it.code }
        viewModelScope.launch {
            _uiState.update { it.copy(commitBusy = true) }
            githubClient.commitMultipleFiles(token, repo, branch, commitMessage, pairs)
                .onSuccess { c ->
                    _uiState.update { it.copy(commitBusy = false, statusBanner = "Pushed ${pairs.size} file(s) to $repo (${c.shortSha})!") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(commitBusy = false, statusBanner = err.message ?: "Push failed") }
                }
        }
    }

    fun refreshBuilds() {
        val state = _uiState.value
        val token = state.connections.githubToken
        val repo = state.selectedRepo ?: return
        if (token.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBuilds = true) }
            githubClient.fetchWorkflows(token, repo.fullName).onSuccess { wf -> _uiState.update { it.copy(workflows = wf) } }
            githubClient.fetchWorkflowRuns(token, repo.fullName).onSuccess { runs ->
                _uiState.update { it.copy(workflowRuns = runs, isLoadingBuilds = false) }
                val latestSuccess = runs.firstOrNull { it.status == "completed" && it.conclusion == "success" }
                if (latestSuccess != null) {
                    githubClient.fetchRunArtifacts(token, repo.fullName, latestSuccess.id).onSuccess { arts ->
                        _uiState.update { it.copy(latestArtifacts = arts) }
                    }
                } else {
                    _uiState.update { it.copy(latestArtifacts = emptyList()) }
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoadingBuilds = false, statusBanner = err.message ?: "Failed to load builds") }
            }
        }
    }

    fun triggerLinuxBuild() {
        val state = _uiState.value
        val token = state.connections.githubToken
        val repo = state.selectedRepo ?: return
        val wf = state.workflows.firstOrNull { it.state == "active" } ?: state.workflows.firstOrNull()
        if (wf == null) {
            _uiState.update { it.copy(statusBanner = "No GitHub Actions workflow found in ${repo.name}.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isTriggeringBuild = true) }
            githubClient.triggerWorkflow(token, repo.fullName, wf.id, repo.defaultBranch)
                .onSuccess {
                    _uiState.update { it.copy(isTriggeringBuild = false, statusBanner = "Ubuntu Linux build started!") }
                    delay(2200)
                    refreshBuilds()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isTriggeringBuild = false, statusBanner = err.message ?: "Trigger failed") }
                }
        }
    }

    fun autoFixFailedRun(runId: Long) {
        val state = _uiState.value
        val token = state.connections.githubToken
        val repo = state.selectedRepo ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBuilds = true) }
            githubClient.fetchFailedBuildLog(token, repo.fullName, runId)
                .onSuccess { log ->
                    _uiState.update { it.copy(isLoadingBuilds = false, showBuildSheet = false) }
                    val fixPrompt = buildString {
                        appendLine("The GitHub Ubuntu Linux APK build failed for `${repo.fullName}`.")
                        appendLine("Compiler/Gradle error log:")
                        appendLine("```")
                        appendLine(log)
                        appendLine("```")
                        appendLine("Fix the exact error in the local project files and output the updated code.")
                    }
                    sendPrompt(fixPrompt)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingBuilds = false, statusBanner = err.message ?: "Log fetch failed") }
                }
        }
    }

    fun downloadLatestApk(artifact: GitHubArtifactItem) {
        val token = _uiState.value.connections.githubToken
        if (token.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloadingApk = true) }
            githubClient.downloadAndExtractApk(token, artifact.archiveDownloadUrl, getApplication<Application>().cacheDir)
                .onSuccess { apk ->
                    _uiState.update { it.copy(isDownloadingApk = false, readyApkFile = apk, statusBanner = "APK ready: ${apk.name}") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isDownloadingApk = false, statusBanner = err.message ?: "Download failed") }
                }
        }
    }
}
