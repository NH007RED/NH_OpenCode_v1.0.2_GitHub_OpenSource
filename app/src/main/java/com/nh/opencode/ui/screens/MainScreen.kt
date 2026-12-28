package com.nh.opencode.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AutoAwesome
import com.nh.opencode.util.PreFlightValidator
import com.nh.opencode.util.PromptEnhancer
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.nh.opencode.R
import com.nh.opencode.core.FirebaseRealtimeManager
import com.nh.opencode.core.NhCreditVault
import com.nh.opencode.model.WorkspaceMode
import com.nh.opencode.ui.components.BabySpeakingPopup
import com.nh.opencode.ui.components.ChatMessageItem
import com.nh.opencode.ui.components.ClaudeComposerBar
import com.nh.opencode.ui.components.ClaudeStarburstHero
import com.nh.opencode.ui.components.FloatingTerminalOverlay
import com.nh.opencode.ui.components.WarmBottomNav
import com.nh.opencode.ui.components.WarmCapsuleIconButton
import com.nh.opencode.ui.components.WarmHeaderCapsule
import com.nh.opencode.ui.components.WarmMenuCircleButton
import com.nh.opencode.ui.components.WarmSplashOverlay
import com.nh.opencode.ui.components.WarmTab
import com.nh.opencode.ui.theme.LocalClaudePalette
import com.nh.opencode.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val babySpeaking by viewModel.babySpeakingState.collectAsState()
    val cfUserCount by NhCreditVault.totalUsers.collectAsState()
    val fbUserCount by FirebaseRealtimeManager.totalUsers.collectAsState()
    val fbOnlineCount by FirebaseRealtimeManager.onlineUsers.collectAsState()
    val liveUserCount = maxOf(cfUserCount, fbUserCount)
    val palette = LocalClaudePalette.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var inputText by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(WarmTab.CHAT) }
    var showSplash by remember { mutableStateOf(true) }
    var showProTools by remember { mutableStateOf(false) }
    var showThemeStudio by remember { mutableStateOf(false) }
    var showPromptSkills by remember { mutableStateOf(false) }
    var showSketchpad by remember { mutableStateOf(false) }
    var showBackendStudio by remember { mutableStateOf(false) }
    var showScreenFlowMap by remember { mutableStateOf(false) }
    var showUiDoctor by remember { mutableStateOf(false) }
    var pendingPreBuildPrompt by remember { mutableStateOf<String?>(null) }
    var promptSkills by remember { mutableStateOf(PromptSkillsVault.load(context)) }
    var lockedThemeBlueprint by remember { mutableStateOf("") }
    var lockedThemeLabel by remember { mutableStateOf("") }
    var lockedBackendBlueprint by remember { mutableStateOf("") }
    var lockedBackendLabel by remember { mutableStateOf("") }

    fun sendWithProEnhancements(rawText: String, forceAutopilot: Boolean = false, skipLocks: Boolean = false) {
        if (skipLocks) {
            if (forceAutopilot || state.autopilotMode) {
                viewModel.requestAutopilotSetup(rawText)
            } else {
                viewModel.sendPrompt(rawText)
            }
            return
        }
        val skillsBlock = PromptSkillsVault.buildActivePromptBlock(promptSkills)
        val themeBlock = if (lockedThemeBlueprint.isNotBlank()) {
            buildString {
                appendLine()
                appendLine(lockedThemeBlueprint)
            }
        } else ""
        val backendBlock = if (lockedBackendBlueprint.isNotBlank()) {
            buildString {
                appendLine()
                appendLine(lockedBackendBlueprint)
            }
        } else ""
        val enhanced = if (skillsBlock.isNotBlank() || themeBlock.isNotBlank() || backendBlock.isNotBlank()) {
            buildString {
                appendLine(rawText)
                append(themeBlock)
                append(backendBlock)
                append(skillsBlock)
            }
        } else rawText
        if (forceAutopilot || state.autopilotMode) {
            viewModel.requestAutopilotSetup(enhanced)
        } else {
            viewModel.sendPrompt(enhanced)
        }
    }

    LaunchedEffect(Unit) {
        delay(700L)
        showSplash = false
    }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(state.shareFileEvent) {
        val fileToShare = state.shareFileEvent ?: return@LaunchedEffect
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", fileToShare)
            val mime = if (fileToShare.name.endsWith(".apk", ignoreCase = true)) {
                "application/vnd.android.package-archive"
            } else {
                "application/zip"
            }
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share ${fileToShare.name}"))
        }
        viewModel.clearShareFileEvent()
    }

    LaunchedEffect(state.readyApkFile) {
        val apk = state.readyApkFile ?: return@LaunchedEffect
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
        }
        viewModel.clearReadyApk()
    }

    if (showSplash && !state.showConnectScreen) {
        WarmSplashOverlay()
        return
    }

    if (state.showConnectScreen) {
        ConnectAccountScreen(
            connections = state.connections,
            detectedBackupFile = state.detectedBackupFile,
            isImportingBackup = state.isImportingBackup,
            isInstallingAgy = state.isInstallingAgy,
            importPercent = state.importPercent,
            importStatus = state.importStatus,
            oauthSignInUrl = state.oauthSignInUrl,
            oauthLiveStatus = state.oauthLiveStatus,
            isLoginRunning = state.isLoginRunning,
            isBusy = state.authBusy,
            errorMessage = state.authError,
            onPickBackupUri = { uri -> viewModel.importTermuxBackupFromUri(uri) },
            onImportDetectedBackup = { file -> viewModel.importDetectedBackupFile(file) },
            onInstallFreshBootstrap = { viewModel.installFreshTermuxBootstrap() },
            onInstallAgyCli = { viewModel.downloadAndInstallAgyCli() },
            onStartGoogleSignIn = { viewModel.startAgyGoogleSignIn() },
            onSwitchAccount = { viewModel.switchAgyAccount() },
            onSubmitAuthCode = { code -> viewModel.submitAgyAuthCode(code) },
            onRefreshLoginStatus = { viewModel.refreshAgyLoginStatus() },
            onVerifyGitHub = { token -> viewModel.connectGitHubToken(token) },
            onContinueAnyway = { viewModel.openConnectScreen(false) },
        )
        return
    }

    val currentMessages = state.currentSession?.messages.orEmpty()
    val allArtifacts = remember(state.sessions) {
        state.sessions
            .flatMap { it.messages }
            .flatMap { it.artifacts }
            .reversed()
    }
    val currentSessionArtifacts = remember(currentMessages) {
        currentMessages.flatMap { it.artifacts }.reversed()
    }

    val isNearBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total == 0) true
            else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= total - 2
            }
        }
    }
    val lastMsg = currentMessages.lastOrNull()
    LaunchedEffect(currentMessages.size, lastMsg?.content?.length, lastMsg?.agentSteps?.size) {
        if (activeTab == WarmTab.CHAT && currentMessages.isNotEmpty() && isNearBottom) {
            listState.animateScrollToItem(currentMessages.lastIndex)
        }
    }

    val isKeyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val solidPillBg = if (palette.isDark) Color(0xFFF3F2EC) else Color(0xFF141413)
    val solidPillContent = if (palette.isDark) Color(0xFF141413) else Color.White

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = palette.bgElevated, modifier = Modifier.width(300.dp)) {
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp)) {
                    Text(
                        text = "NH OpenCode",
                        fontFamily = FontFamily.Serif,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = if (state.connections.runtimeInstalled) "Antigravity CLI • /sdcard/NHOpenCode" else "Import Termux Backup to Start",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.accentTerracotta,
                        modifier = Modifier.fillMaxWidth().clickable {
                            viewModel.startNewChat()
                            activeTab = WarmTab.CHAT
                            scope.launch { drawerState.close() }
                        },
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("New Chat", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "RECENT CHATS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (state.sessions.isEmpty()) {
                            item {
                                Text(
                                    text = "No chats yet. Start coding with Antigravity CLI!",
                                    fontSize = 13.sp,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        } else {
                            items(state.sessions, key = { it.id }) { session ->
                                val active = session.id == state.currentSessionId
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                        .background(if (active) palette.bgSurface else Color.Transparent)
                                        .clickable {
                                            viewModel.openSession(session.id)
                                            activeTab = WarmTab.CHAT
                                            scope.launch { drawerState.close() }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = session.title,
                                        fontSize = 13.5.sp,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(17.dp).clickable { viewModel.deleteSession(session.id) },
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.borderSubtle, modifier = Modifier.padding(vertical = 10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (state.isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (state.isDarkTheme) "Dark Theme" else "Warm Light Theme",
                                fontSize = 13.5.sp,
                                color = palette.textPrimary,
                            )
                        }
                        Switch(
                            checked = state.isDarkTheme,
                            onCheckedChange = { viewModel.toggleTheme() },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.accentTerracotta),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(text = "Baby Voice Alerts", fontSize = 13.5.sp, color = palette.textPrimary)
                        }
                        Switch(
                            checked = state.voiceAlertsEnabled,
                            onCheckedChange = { viewModel.toggleVoiceAlerts() },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.accentTerracotta),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.isOnlineVoice) "Voice: Online (Gemini)" else "Voice: Offline (Instant)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = if (state.isOnlineVoice) "Live dynamic Leda + smart cache" else "0ms instant studio MP3 clips",
                                fontSize = 11.sp,
                                color = palette.textSecondary,
                            )
                        }
                        Switch(
                            checked = state.isOnlineVoice,
                            onCheckedChange = { viewModel.toggleOnlineVoice() },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.accentTerracotta),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accentSoft,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp).clickable {
                            viewModel.testAndCycleBabyVoice()
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(text = "Test Studio Baby Voice", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = palette.accentTerracotta)
                        }
                    }

                    var ttsKeyDraft by remember(state.geminiTtsKey) { mutableStateOf(state.geminiTtsKey) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    ) {
                        OutlinedTextField(
                            value = ttsKeyDraft,
                            onValueChange = { ttsKeyDraft = it },
                            placeholder = { Text("Gemini Key (Optional Live Voice)", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.accentTerracotta,
                            modifier = Modifier.clickable { viewModel.saveGeminiTtsKey(ttsKeyDraft) },
                        ) {
                            Text(
                                text = "Save",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.bgSurface,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.weight(1f).clickable {
                                scope.launch { drawerState.close() }
                                viewModel.openBuiltApksSheet(true)
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.Android, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("My APKs", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.bgSurface,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.weight(1f).clickable {
                                scope.launch { drawerState.close() }
                                viewModel.exportCleanProjectZip()
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Export ZIP", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.accentSoft,
                            border = BorderStroke(1.dp, palette.accentTerracotta.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable {
                                scope.launch { drawerState.close() }
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                }
                            },
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Layers, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(text = "Enable Popup Over Other Apps", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.accentTerracotta)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.bgSurface,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.fillMaxWidth().clickable {
                            scope.launch { drawerState.close() }
                            viewModel.openConnectScreen(true)
                        },
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(text = "Antigravity Setup & GitHub", fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    val creditLabel = stringResource(R.string.developer_credit)
                    val tgUrl = stringResource(R.string.developer_telegram)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(tgUrl))) }
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = creditLabel,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textSecondary,
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.accentSoft,
                        ) {
                            Text(
                                text = if (liveUserCount > 0) "$liveUserCount Users • $fbOnlineCount On" else "Live",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accentTerracotta,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = palette.bgPrimary,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                androidx.compose.animation.AnimatedVisibility(visible = !isKeyboardVisible) {
                    WarmBottomNav(
                        activeTab = activeTab,
                        onSelectTab = { activeTab = it },
                        modifier = Modifier.navigationBarsPadding(),
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .imePadding(),
            ) {
                when (activeTab) {
                    WarmTab.CHAT -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Warm-Paper Floating Top Bar (matching NH Antigravity screenshot 1232472.jpg)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                WarmMenuCircleButton(onClick = { scope.launch { drawerState.open() } })

                                WarmHeaderCapsule {
                                    WarmCapsuleIconButton(
                                        icon = Icons.Outlined.AutoAwesome,
                                        contentDescription = "Pro Studio & Plug-Ins",
                                        active = lockedThemeBlueprint.isNotBlank(),
                                        onClick = { showProTools = true },
                                    )
                                    WarmCapsuleIconButton(
                                        icon = Icons.Rounded.Bolt,
                                        contentDescription = "Autopilot Mode",
                                        active = state.autopilotMode,
                                        tintOverride = if (state.autopilotMode) palette.accentTerracotta else palette.textPrimary,
                                        onClick = { viewModel.toggleAutopilotMode() },
                                    )
                                    WarmCapsuleIconButton(
                                        icon = Icons.Outlined.Terminal,
                                        contentDescription = "Build Panel & Logs",
                                        onClick = { viewModel.openBuildSheet(true) },
                                    )
                                    WarmCapsuleIconButton(
                                        icon = Icons.Outlined.EditNote,
                                        contentDescription = "Antigravity Setup & GitHub",
                                        onClick = { viewModel.openConnectScreen(true) },
                                    )
                                    if (state.currentSession != null) {
                                        WarmCapsuleIconButton(
                                            icon = Icons.Rounded.Add,
                                            contentDescription = "New Chat",
                                            onClick = { viewModel.startNewChat() },
                                        )
                                    }
                                }
                            }

                            // Active Repo & Build Status Card (matching screenshot 1232472.jpg)
                            val activeRepo = state.selectedRepo
                            val showRepoBuildStrip = activeRepo != null || !state.autopilotStageText.isNullOrBlank()
                            if (showRepoBuildStrip) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.bgElevated,
                                    border = BorderStroke(0.7.dp, palette.borderSubtle),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 3.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (state.isProcessing) palette.accentTerracotta else palette.statusGreen)
                                        )
                                        Spacer(Modifier.width(9.dp))
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { viewModel.openRepoPicker(true) },
                                        ) {
                                            Text(
                                                text = activeRepo?.fullName
                                                    ?: File(state.connections.selectedLocalPath).name.ifBlank { "NH OpenCode" },
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = state.autopilotStageText
                                                    ?: if (state.autopilotMode) "Autopilot ON · Ready to build APK" else "Tap to browse files or build APK",
                                                fontSize = 11.sp,
                                                color = if (state.isProcessing) palette.accentTerracotta else palette.statusGreen,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            onClick = { viewModel.openBuiltApksSheet(true) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color(0xFF2E9E5B),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(Icons.Outlined.Android, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("APK", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            onClick = { viewModel.openBuildSheet(true) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = solidPillBg,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(Icons.Outlined.Build, contentDescription = null, tint = solidPillContent, modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Build", color = solidPillContent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }

                            // Resume Autopilot Checkpoint Card (100% preserved)
                            val checkpoint = state.activeCheckpoint
                            if (checkpoint != null && !state.isProcessing) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.bgElevated,
                                    border = BorderStroke(1.dp, palette.accentTerracotta.copy(alpha = 0.70f)),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 5.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Resume Autopilot • ${checkpoint.projectName}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "Saved at ${checkpoint.stage} (Attempt ${checkpoint.currentAttempt})",
                                                fontSize = 11.sp,
                                                color = palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        if (checkpoint.lastErrorLog.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = palette.bgSurface,
                                                border = BorderStroke(1.dp, palette.borderSubtle),
                                                modifier = Modifier.clickable {
                                                    clipboard.setText(AnnotatedString(checkpoint.lastErrorLog))
                                                    viewModel.showStatusBanner("Last Autopilot error log copied to clipboard!")
                                                },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Last Error", tint = palette.textSecondary, modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(3.dp))
                                                    Text("Log", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                                                }
                                            }
                                            Spacer(Modifier.width(5.dp))
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.accentTerracotta,
                                            modifier = Modifier.clickable { viewModel.resumeAutopilotFromCheckpoint() },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = Color.White, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(2.dp))
                                                Text("Resume", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                            }
                                        }
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Discard",
                                            tint = palette.textSecondary,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .clickable { viewModel.discardAutopilotCheckpoint() }
                                                .padding(3.dp),
                                        )
                                    }
                                }
                            }

                            // Chat Feed or Warm Starburst Welcome
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (currentMessages.isEmpty()) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        ClaudeStarburstHero(size = 76.dp, animate = true)
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = dynamicGreeting(),
                                            style = MaterialTheme.typography.displaySmall,
                                            color = palette.textPrimary,
                                        )
                                        Spacer(Modifier.height(10.dp))

                                        val ready = state.connections.runtimeInstalled && state.connections.agyLoggedIn
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = palette.bgElevated,
                                            border = BorderStroke(0.8.dp, palette.borderSubtle),
                                            modifier = Modifier.clickable { viewModel.openConnectScreen(true) },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(if (ready) palette.statusGreen else palette.accentTerracotta)
                                                )
                                                Spacer(Modifier.width(7.dp))
                                                Text(
                                                    text = when {
                                                        ready && state.connections.isGitHubConnected -> "OpenCode • @${state.connections.githubUsername}"
                                                        ready -> "Antigravity CLI • Active"
                                                        state.connections.runtimeInstalled -> "Sign in to Antigravity"
                                                        else -> "Import Termux Backup"
                                                    },
                                                    fontSize = 12.5.sp,
                                                    color = palette.textSecondary,
                                                    fontWeight = FontWeight.Medium,
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(28.dp))

                                        val quickPrompts = listOf(
                                            "Explain Repo" to "Explain the architecture and key files of this project.",
                                            "Fix Bug" to "Analyze the project files and fix any bugs or crashes.",
                                            "Premium UI" to "Upgrade this app's UI design to a clean, modern premium layout.",
                                            "Refactor" to "Refactor this codebase for cleaner structure and performance.",
                                        )

                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            quickPrompts.chunked(2).forEach { rowItems ->
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                                    rowItems.forEach { (label, template) ->
                                                        Surface(
                                                            shape = RoundedCornerShape(22.dp),
                                                            color = palette.bgElevated,
                                                            border = BorderStroke(0.8.dp, palette.borderSubtle),
                                                            modifier = Modifier.weight(1f).clickable {
                                                                if (state.connections.runtimeInstalled) {
                                                                    viewModel.sendPrompt(template)
                                                                } else {
                                                                    inputText = template
                                                                    viewModel.openConnectScreen(true)
                                                                }
                                                            },
                                                        ) {
                                                            Box(
                                                                modifier = Modifier.padding(vertical = 13.dp, horizontal = 12.dp),
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                Text(
                                                                    text = label,
                                                                    fontSize = 14.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                    color = palette.textPrimary,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        LazyColumn(
                                            state = listState,
                                            contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
                                            modifier = Modifier.fillMaxSize(),
                                        ) {
                                            items(currentMessages, key = { it.id }) { message ->
                                                ChatMessageItem(
                                                    message = message,
                                                    isCommitting = state.commitBusy,
                                                    onOpenArtifact = { viewModel.openArtifact(it) },
                                                    onPushAllArtifacts = { list ->
                                                        viewModel.commitAllArtifactsToGitHub(
                                                            artifacts = list,
                                                            commitMessage = "Update ${list.size} file(s) via NH OpenCode",
                                                        )
                                                    },
                                                    onRegenerate = { msgId -> viewModel.regenerateFromMessage(msgId) },
                                                    onCopied = {
                                                        scope.launch { snackbarHostState.showSnackbar("Copied to clipboard") }
                                                    },
                                                )
                                            }
                                        }

                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = !isNearBottom && currentMessages.isNotEmpty(),
                                            enter = fadeIn() + scaleIn(initialScale = 0.85f),
                                            exit = fadeOut() + scaleOut(targetScale = 0.85f),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 16.dp, bottom = 12.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = palette.bgElevated,
                                                border = BorderStroke(1.dp, palette.accentTerracotta.copy(alpha = 0.45f)),
                                                shadowElevation = 4.dp,
                                                modifier = Modifier.clickable {
                                                    scope.launch {
                                                        if (currentMessages.isNotEmpty()) {
                                                            listState.animateScrollToItem(currentMessages.lastIndex)
                                                        }
                                                    }
                                                },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ArrowDownward,
                                                        contentDescription = "Jump to bottom",
                                                        tint = palette.accentTerracotta,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = "Bottom",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = palette.textPrimary,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Composer Bar at bottom of Chat tab
                            ClaudeComposerBar(
                                inputText = inputText,
                                onInputChange = { inputText = it },
                                attachedFiles = state.attachedFiles,
                                onRemoveAttachedFile = { viewModel.removeAttachedFile(it) },
                                repos = state.repos,
                                isGitHubConnected = state.connections.isGitHubConnected,
                                availableModels = state.availableModels,
                                selectedModel = state.selectedModel,
                                isFetchingModels = state.isFetchingModels,
                                onSelectModel = { viewModel.selectModel(it) },
                                onFetchModelsClick = { viewModel.fetchLiveAgyModels() },
                                onMentionRepoSelect = { repo, openFiles ->
                                    viewModel.selectRepo(repo)
                                    if (openFiles) viewModel.openRepoPicker(true)
                                },
                                onConnectGitHubClick = { viewModel.openConnectScreen(true) },
                                isProcessing = state.isProcessing,
                                onAttachClick = { viewModel.openRepoPicker(true) },
                                activeThemeLabel = lockedThemeLabel,
                                activeBackendLabel = lockedBackendLabel,
                                onOpenThemeStudio = { showThemeStudio = true },
                                onOpenBackendStudio = { showBackendStudio = true },
                                onEnhancePromptClick = {
                                    val upgraded = PromptEnhancer.enhancePrompt(inputText)
                                    inputText = upgraded
                                    viewModel.showStatusBanner("Prompt enhanced into Pro Android blueprint!")
                                },
                                onOpenUiDoctor = { showUiDoctor = true },
                                onSendClick = {
                                    val text = inputText
                                    if (text.isNotBlank()) {
                                        inputText = ""
                                        if (state.autopilotMode && PromptEnhancer.looksLikeAppBuildPrompt(text)) {
                                            pendingPreBuildPrompt = text
                                        } else {
                                            sendWithProEnhancements(text)
                                        }
                                    }
                                },
                                onStopClick = { viewModel.stopGeneration() },
                            )
                        }
                    }

                    WarmTab.PROJECTS -> ProjectsTabView(
                        repos = state.repos,
                        selectedRepo = state.selectedRepo,
                        isGitHubConnected = state.connections.isGitHubConnected,
                        isLoadingRepos = state.isLoadingRepos,
                        workspaceMode = state.connections.workspaceMode,
                        selectedLocalPath = state.connections.selectedLocalPath,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onRefreshRepos = { viewModel.refreshRepos() },
                        onOpenRepoInChat = { repo ->
                            viewModel.selectRepo(repo)
                            activeTab = WarmTab.CHAT
                            viewModel.showStatusBanner("Selected ${repo.fullName}")
                        },
                        onOpenRepoPicker = { viewModel.openRepoPicker(true) },
                        onOpenConnectScreen = { viewModel.openConnectScreen(true) },
                        onStartNewProjectPrompt = { prompt ->
                            activeTab = WarmTab.CHAT
                            viewModel.requestAutopilotSetup(prompt)
                        },
                        githubToken = state.connections.githubToken,
                        onSendPromptToChat = { prompt ->
                            activeTab = WarmTab.CHAT
                            sendWithProEnhancements(prompt)
                        },
                        onShowStatus = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                    )

                    WarmTab.CODE -> CodeTabView(
                        selectedRepo = state.selectedRepo,
                        workspaceMode = state.connections.workspaceMode,
                        selectedLocalPath = state.connections.selectedLocalPath,
                        attachedFiles = state.attachedFiles,
                        sessionArtifacts = currentSessionArtifacts,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenRepoPicker = { viewModel.openRepoPicker(true) },
                        onToggleTerminal = { viewModel.openFloatingTerminal(!state.showFloatingTerminal) },
                        onExportZip = { viewModel.exportCleanProjectZip() },
                        onOpenBuildSheet = { viewModel.openBuildSheet(true) },
                        onOpenArtifact = { viewModel.openArtifact(it) },
                        onCopyCode = { code ->
                            clipboard.setText(AnnotatedString(code))
                            scope.launch { snackbarHostState.showSnackbar("Copied code to clipboard") }
                        },
                        onExplainCode = { title, code ->
                            activeTab = WarmTab.CHAT
                            val explainPrompt = buildString {
                                appendLine("Explain `$title` in simple Hinglish step-by-step (what each section does and how to customize it):")
                                appendLine()
                                appendLine("```")
                                appendLine(code.take(4500))
                                append("```")
                            }
                            viewModel.sendPrompt(explainPrompt)
                        },
                        onRunPreFlight = {
                            val report = PreFlightValidator.scan(state.attachedFiles, currentSessionArtifacts)
                            val msg = if (report.isClean) {
                                "Pre-Flight OK: ${report.filesChecked} file(s) scanned — 0 errors, 0 secret leaks!"
                            } else {
                                "Pre-Flight Alert: ${report.issues.size} issue(s) (${report.secretCount} secrets, ${report.errorCount} errors). Open Pro Studio for details."
                            }
                            viewModel.showStatusBanner(msg)
                        },
                        onOpenScreenFlowMap = { showScreenFlowMap = true },
                    )

                    WarmTab.ARTIFACTS -> ArtifactsTabView(
                        artifacts = allArtifacts,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenBuiltApks = { viewModel.openBuiltApksSheet(true) },
                        onExportZip = { viewModel.exportCleanProjectZip() },
                        onOpenArtifact = { viewModel.openArtifact(it) },
                        onCopyArtifact = { art ->
                            clipboard.setText(AnnotatedString(art.code))
                            scope.launch { snackbarHostState.showSnackbar("Copied ${art.fileName}") }
                        },
                        onGeneratePrompt = { p ->
                            activeTab = WarmTab.CHAT
                            if (state.autopilotMode) {
                                viewModel.requestAutopilotSetup(p)
                            } else {
                                viewModel.sendPrompt(p)
                            }
                        },
                    )
                }

                // Global Overlays (Baby Voice Popup + Floating Live Terminal — 100% preserved)
                BabySpeakingPopup(
                    state = babySpeaking,
                    onDismiss = { viewModel.dismissBabyVoicePopup() },
                    modifier = Modifier.align(Alignment.Center),
                )

                if (state.showFloatingTerminal) {
                    FloatingTerminalOverlay(
                        logs = state.liveTerminalLogs,
                        editedFiles = state.liveEditedFiles,
                        isRunning = state.isProcessing,
                        isMinimized = state.isFloatingTerminalMinimized,
                        onToggleMinimize = { viewModel.toggleFloatingTerminalMinimize() },
                        onClearLogs = { viewModel.clearFloatingTerminalLogs() },
                        onClose = { viewModel.openFloatingTerminal(false) },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 58.dp),
                    )
                }
            }
        }
    }

    // All Existing Bottom Sheets — 100% Preserved & Unchanged Callbacks
    if (state.showBuiltApksSheet) {
        BuiltApksBottomSheet(
            apks = state.builtApks,
            onDismiss = { viewModel.openBuiltApksSheet(false) },
            onInstallApk = { apk -> viewModel.installSavedApk(apk) },
            onShareApk = { apk -> viewModel.shareFile(apk) },
            onDeleteApk = { item -> viewModel.deleteSavedApk(item) },
        )
    }

    if (state.showRepoPickerSheet) {
        RepoPickerBottomSheet(
            workspaceMode = state.connections.workspaceMode,
            selectedLocalPath = state.connections.selectedLocalPath,
            repos = state.repos,
            selectedRepo = state.selectedRepo,
            currentPath = state.currentTreePath,
            treeItems = state.treeItems,
            isLoadingRepos = state.isLoadingRepos,
            isLoadingTree = state.isLoadingTree,
            onDismiss = { viewModel.openRepoPicker(false) },
            onRefreshRepos = { viewModel.refreshRepos() },
            onSelectRepo = { viewModel.selectRepo(it) },
            onSyncRepoFresh = { viewModel.syncSelectedGitHubRepoFresh() },
            onOpenFolder = { path -> state.selectedRepo?.let { viewModel.loadTree(it, path) } },
            onNavigateUp = { viewModel.navigateTreeUp() },
            onAttachFile = { viewModel.attachRepoFile(it) },
            onSelectLocalPath = { path -> viewModel.selectLocalWorkspacePath(path) },
        )
    }

    if (state.showBuildSheet) {
        BuildPanelBottomSheet(
            repos = state.repos,
            selectedRepo = state.selectedRepo,
            runs = state.workflowRuns,
            artifacts = state.latestArtifacts,
            isLoadingBuilds = state.isLoadingBuilds,
            isTriggeringBuild = state.isTriggeringBuild,
            isDownloadingApk = state.isDownloadingApk,
            onDismiss = { viewModel.openBuildSheet(false) },
            onSelectRepo = { viewModel.selectRepo(it) },
            onRefreshBuilds = { viewModel.refreshBuilds() },
            onTriggerBuild = { viewModel.triggerLinuxBuild() },
            onAutoFixRun = { runId -> viewModel.autoFixFailedRun(runId) },
            onCopyRunLog = { runId -> viewModel.copyFailedRunLog(runId) { log -> clipboard.setText(AnnotatedString(log)) } },
            onDownloadApk = { art -> viewModel.downloadLatestApk(art) },
        )
    }

    state.pendingAutopilotPrompt?.let { pendingPrompt ->
        AutopilotSetupBottomSheet(
            prompt = pendingPrompt,
            workspaceRoot = state.connections.workspaceDir,
            repos = state.repos,
            selectedRepo = state.selectedRepo,
            savedVault = state.signingVault,
            isGitHubConnected = state.connections.isGitHubConnected,
            onDismiss = { viewModel.dismissAutopilotSetup() },
            onStartAutopilot = { name, folder, isNew, isPriv, isRel, existingRepo, incWf, vault, autoStructure ->
                viewModel.startAutopilotPipeline(name, folder, isNew, isPriv, isRel, existingRepo, incWf, vault, autoStructure)
            },
        )
    }

    state.activeArtifact?.let { artifact ->
        ArtifactBottomSheet(
            artifact = artifact,
            defaultBranch = state.selectedRepo?.defaultBranch ?: "main",
            isCommitting = state.commitBusy,
            onDismiss = { viewModel.openArtifact(null) },
            onCopied = { scope.launch { snackbarHostState.showSnackbar("Copied ${artifact.fileName}") } },
            onCommit = { path, branch, msg -> viewModel.commitArtifactToGitHub(artifact, path, branch, msg) },
        )
    }

    if (showProTools) {
        ProToolsBottomSheet(
            activeRepoName = state.selectedRepo?.name ?: File(state.connections.selectedLocalPath).name,
            activeThemeLabel = lockedThemeLabel,
            activeBackendLabel = lockedBackendLabel,
            activeSkillCount = promptSkills.count { it.enabled },
            onDismiss = { showProTools = false },
            onOpenThemeStudio = { showThemeStudio = true },
            onOpenBackendStudio = { showBackendStudio = true },
            onOpenScreenFlowMap = { showScreenFlowMap = true },
            onOpenUiDoctor = { showUiDoctor = true },
            onOpenPromptSkills = { showPromptSkills = true },
            onOpenSketchpad = { showSketchpad = true },
            onRunPreFlightCheck = { PreFlightValidator.scan(state.attachedFiles, currentSessionArtifacts) },
            onInjectPluginPrompt = { pluginPrompt ->
                activeTab = WarmTab.CHAT
                sendWithProEnhancements(pluginPrompt)
            },
            onCopyReleasePost = { post ->
                clipboard.setText(AnnotatedString(post))
                viewModel.showStatusBanner("Release Post copied — ready to paste in Telegram/WhatsApp!")
            },
        )
    }

    if (showThemeStudio) {
        LiveThemeStudioBottomSheet(
            onDismiss = { showThemeStudio = false },
            onApplyThemeToPrompt = { blueprint, label ->
                lockedThemeBlueprint = blueprint
                lockedThemeLabel = label
                viewModel.showStatusBanner("Locked Theme Studio preset: $label")
            },
            onCopyThemeKt = { ktCode ->
                clipboard.setText(AnnotatedString(ktCode))
                viewModel.showStatusBanner("Copied complete Theme.kt to clipboard!")
            },
        )
    }

    if (showPromptSkills) {
        PromptSkillsBottomSheet(
            rules = promptSkills,
            onToggleRule = { ruleId ->
                val updated = promptSkills.map { if (it.id == ruleId) it.copy(enabled = !it.enabled) else it }
                promptSkills = updated
                PromptSkillsVault.save(context, updated)
            },
            onAddRule = { title, instruction ->
                val updated = promptSkills + PromptSkillRule(
                    id = java.util.UUID.randomUUID().toString(),
                    title = title,
                    instruction = instruction,
                    enabled = true,
                    isBuiltIn = false,
                )
                promptSkills = updated
                PromptSkillsVault.save(context, updated)
                viewModel.showStatusBanner("Added skill rule: $title")
            },
            onDeleteRule = { ruleId ->
                val updated = promptSkills.filterNot { it.id == ruleId }
                promptSkills = updated
                PromptSkillsVault.save(context, updated)
            },
            onDismiss = { showPromptSkills = false },
        )
    }

    if (showSketchpad) {
        UiSketchpadBottomSheet(
            onDismiss = { showSketchpad = false },
            onSendSketchPrompt = { sketchPath, note ->
                activeTab = WarmTab.CHAT
                sendWithProEnhancements("UI Wireframe Sketch saved at `$sketchPath`. $note")
            },
        )
    }

    if (showBackendStudio) {
        BackendAdminStudioBottomSheet(
            hasActiveLock = lockedBackendBlueprint.isNotBlank(),
            onDismiss = { showBackendStudio = false },
            onLockBackendBlueprint = { blueprint, label ->
                lockedBackendBlueprint = blueprint
                lockedBackendLabel = label
                viewModel.showStatusBanner("Locked Backend Studio: $label")
            },
            onClearBackendLock = {
                lockedBackendBlueprint = ""
                lockedBackendLabel = ""
                viewModel.showStatusBanner("Cleared Backend Studio lock")
            },
        )
    }

    if (showScreenFlowMap) {
        ScreenFlowMapBottomSheet(
            attachedFiles = state.attachedFiles,
            sessionArtifacts = currentSessionArtifacts,
            onDismiss = { showScreenFlowMap = false },
            onOpenArtifact = { viewModel.openArtifact(it) },
        )
    }

    if (showUiDoctor) {
        ScreenshotUiDoctorBottomSheet(
            workspaceBasePath = state.connections.selectedLocalPath.ifBlank { state.connections.workspaceDir },
            attachedFiles = state.attachedFiles,
            sessionArtifacts = currentSessionArtifacts,
            isAutopilotOn = state.autopilotMode,
            onDismiss = { showUiDoctor = false },
            onSubmitUiFixPrompt = { uiFixPrompt ->
                activeTab = WarmTab.CHAT
                sendWithProEnhancements(uiFixPrompt)
            },
        )
    }

    val preBuildText = pendingPreBuildPrompt
    if (preBuildText != null) {
        PreBuildLaunchBottomSheet(
            promptText = preBuildText,
            activeThemeLabel = lockedThemeLabel,
            activeBackendLabel = lockedBackendLabel,
            onDismiss = { pendingPreBuildPrompt = null },
            onOpenThemeStudio = { showThemeStudio = true },
            onOpenBackendStudio = { showBackendStudio = true },
            onBuildAsIs = {
                pendingPreBuildPrompt = null
                sendWithProEnhancements(preBuildText, forceAutopilot = true, skipLocks = true)
            },
            onBuildWithSetup = {
                pendingPreBuildPrompt = null
                sendWithProEnhancements(preBuildText, forceAutopilot = true, skipLocks = false)
            },
        )
    }
}

private fun dynamicGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}
