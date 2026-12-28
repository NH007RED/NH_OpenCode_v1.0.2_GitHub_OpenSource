package com.nh.opencode.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.content.Context
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Switch
import androidx.compose.ui.text.AnnotatedString
import com.nh.opencode.model.AppConnections
import com.nh.opencode.runtime.OpenCodeConfigStore
import com.nh.opencode.ui.theme.LocalClaudePalette
import java.io.File

@Composable
fun ConnectAccountScreen(
    connections: AppConnections,
    detectedBackupFile: File?,
    isImportingBackup: Boolean,
    isInstallingAgy: Boolean,
    importPercent: Int,
    importStatus: String,
    oauthSignInUrl: String?,
    oauthLiveStatus: String,
    isLoginRunning: Boolean,
    isBusy: Boolean,
    errorMessage: String?,
    onPickBackupUri: (Uri) -> Unit,
    onImportDetectedBackup: (File) -> Unit,
    onInstallFreshBootstrap: () -> Unit,
    onInstallAgyCli: () -> Unit,
    onStartGoogleSignIn: () -> Unit,
    onSwitchAccount: () -> Unit = {},
    onSubmitAuthCode: (String) -> Unit,
    onRefreshLoginStatus: () -> Unit,
    onVerifyGitHub: (String) -> Unit,
    onContinueAnyway: () -> Unit,
) {
    val palette = LocalClaudePalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Antigravity Setup, 1 = GitHub Token
    var authCodeInput by remember { mutableStateOf("") }
    var ghTokenInput by remember { mutableStateOf(connections.githubToken) }

    val hasAllFilesAccess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else true
    val hasOverlayPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        Settings.canDrawOverlays(context)
    } else true
    val isBatteryUnrestricted = runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    }.getOrDefault(false)

    val backupPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickBackupUri(uri)
    }

    val completedSteps = listOf(
        hasAllFilesAccess,
        connections.runtimeInstalled,
        connections.agyInstalled,
        connections.agyLoggedIn,
    ).count { it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgPrimary)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 2-Tab Switcher: Antigravity Setup | GitHub Token
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.bgSurface,
            border = BorderStroke(1.dp, palette.borderSubtle),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                listOf("OpenCode Setup", "GitHub Token").forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) palette.bgElevated else Color.Transparent)
                            .clickable { selectedTab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) palette.textPrimary else palette.textSecondary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = palette.accentTerracotta,
                modifier = Modifier.size(32.dp),
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = if (selectedTab == 0) "NH OpenCode Environment Setup" else "Connect GitHub Account",
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = if (selectedTab == 0) {
                "$completedSteps of 4 steps complete • Native com.nh.opencode Linux Runtime"
            } else {
                "GitHub Classic Token (repo scope) paste karein — @repo sync, Push All aur Linux APK build ke liye."
            },
            fontSize = 12.5.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(16.dp))

        if (!errorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.diffRemovedBg,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            ) {
                Text(
                    text = errorMessage,
                    fontSize = 12.5.sp,
                    color = palette.diffRemovedText,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        if (selectedTab == 0) {
            // STEP 1: Storage Access
            SetupStepCard(
                stepNumber = 1,
                title = "Storage Access",
                subtitle = if (hasAllFilesAccess) "/sdcard/NHOpenCode access granted" else "Required for local workspace & backups",
                isDone = hasAllFilesAccess,
                isActive = !hasAllFilesAccess,
            ) {
                if (!hasAllFilesAccess && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Button(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Grant Storage Permission", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // STEP 2: Linux Runtime (Restore Backup OR Fresh Termux Bootstrap)
            SetupStepCard(
                stepNumber = 2,
                title = "Linux Environment (com.nh.opencode)",
                subtitle = when {
                    isImportingBackup -> "Installing: $importPercent%"
                    connections.runtimeInstalled -> "Native Linux tools ready (com.termux -> com.nh.opencode)"
                    else -> "Restore backup (.tar.gz / .zip) or Fresh Bootstrap"
                },
                isDone = connections.runtimeInstalled && !isImportingBackup,
                isActive = !connections.runtimeInstalled || isImportingBackup,
            ) {
                if (isImportingBackup) {
                    LinearProgressIndicator(
                        progress = { (importPercent / 100f).coerceIn(0f, 1f) },
                        color = palette.accentTerracotta,
                        trackColor = palette.bgSurface,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.bgCodeBlock,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = importStatus.ifBlank { "Preparing extraction..." },
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                } else if (!connections.runtimeInstalled) {
                    if (detectedBackupFile != null) {
                        Button(
                            onClick = { onImportDetectedBackup(detectedBackupFile) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Restore ${detectedBackupFile.name}", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = { backupPicker.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("From a Backup File (.tar.gz / .zip)", color = palette.textPrimary, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onInstallFreshBootstrap,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Fresh Install (Download Termux Bootstrap)", color = palette.textPrimary, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // STEP 3: Antigravity CLI (agy)
            SetupStepCard(
                stepNumber = 3,
                title = "OpenCode ARM64 CLI (opencode)",
                subtitle = when {
                    isInstallingAgy -> "Downloading & installing official agy binary..."
                    connections.agyInstalled -> "Native ARM64 binary ready (Free Models Active)"
                    else -> "Installs official Google Antigravity CLI"
                },
                isDone = connections.agyInstalled && !isInstallingAgy,
                isActive = connections.runtimeInstalled && (!connections.agyInstalled || isInstallingAgy),
            ) {
                if (isInstallingAgy) {
                    LinearProgressIndicator(
                        color = palette.accentTerracotta,
                        trackColor = palette.bgSurface,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.bgCodeBlock,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = oauthLiveStatus.ifBlank { "Fetching https://antigravity.google/cli/install.sh..." },
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                } else if (connections.runtimeInstalled && !connections.agyInstalled) {
                    Button(
                        onClick = onInstallAgyCli,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Download & Install agy CLI", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // STEP 4: Google OAuth Sign-In
            SetupStepCard(
                stepNumber = 4,
                title = "AI Providers & Local Server (127.0.0.1)",
                subtitle = if (connections.agyLoggedIn) "OpenCode Free Models ready • 200+ providers supported" else "Built-in Free Models active • Optional API Key & Local Server",
                isDone = connections.agyLoggedIn,
                isActive = connections.runtimeInstalled && connections.agyInstalled,
            ) {
                if (isLoginRunning || isBusy) {
                    Text(
                        text = oauthLiveStatus.ifBlank { "Verifying login..." },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        color = palette.accentTerracotta,
                        trackColor = palette.bgSurface,
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                    )
                    Spacer(Modifier.height(10.dp))
                }

                var providerCfg by remember { mutableStateOf(OpenCodeConfigStore.load(context)) }
                var keyInput by remember(providerCfg.activeProvider) { mutableStateOf(providerCfg.apiKey) }
                var serverRunning by remember { mutableStateOf(OpenCodeConfigStore.isLocalServerRunning()) }
                var serverMsg by remember { mutableStateOf(if (serverRunning) "Live at http://127.0.0.1:4096" else "Off (Tap switch for Zero-PC local server)") }
                val providers = listOf(
                    "free" to "Free Built-in",
                    "openrouter" to "OpenRouter",
                    "gemini" to "Gemini",
                    "groq" to "Groq",
                    "anthropic" to "Claude",
                    "openai" to "OpenAI",
                )

                Text(
                    text = "OpenCode Free Models bina API key ke kaam karte hain. Extra 200+ models ke liye optional provider select karein:",
                    fontSize = 11.5.sp,
                    color = palette.textSecondary,
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    providers.take(3).forEach { (id, label) ->
                        val active = providerCfg.activeProvider == id
                        Surface(
                            onClick = {
                                providerCfg = providerCfg.copy(activeProvider = id)
                                OpenCodeConfigStore.save(context, providerCfg)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) palette.accentTerracotta.copy(alpha = 0.16f) else palette.bgSurface,
                            border = BorderStroke(if (active) 1.2.dp else 0.7.dp, if (active) palette.accentTerracotta else palette.borderSubtle),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) palette.accentTerracotta else palette.textPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    providers.drop(3).forEach { (id, label) ->
                        val active = providerCfg.activeProvider == id
                        Surface(
                            onClick = {
                                providerCfg = providerCfg.copy(activeProvider = id)
                                OpenCodeConfigStore.save(context, providerCfg)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) palette.accentTerracotta.copy(alpha = 0.16f) else palette.bgSurface,
                            border = BorderStroke(if (active) 1.2.dp else 0.7.dp, if (active) palette.accentTerracotta else palette.borderSubtle),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) palette.accentTerracotta else palette.textPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            )
                        }
                    }
                }

                if (providerCfg.activeProvider != "free") {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("${providerCfg.activeProvider.uppercase()} API Key (Optional)", fontSize = 12.sp) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            providerCfg = providerCfg.copy(apiKey = keyInput.trim())
                            OpenCodeConfigStore.save(context, providerCfg)
                            onRefreshLoginStatus()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Save Provider Key to opencode.json", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.bgSurface,
                    border = BorderStroke(0.7.dp, palette.borderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Local Server (127.0.0.1:4096)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = serverMsg,
                                fontSize = 11.sp,
                                color = if (serverRunning) palette.statusGreen else palette.textSecondary,
                            )
                        }
                        if (serverRunning) {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString("http://127.0.0.1:4096"))
                                serverMsg = "Copied http://127.0.0.1:4096!"
                            }) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = "Copy server URL", tint = palette.accentTerracotta, modifier = Modifier.size(18.dp))
                            }
                        }
                        Switch(
                            checked = serverRunning,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    val res = OpenCodeConfigStore.startLocalServer(context, 4096)
                                    res.onSuccess { url ->
                                        serverRunning = true
                                        serverMsg = "Live at $url (Zero-PC Pairing Ready)"
                                    }.onFailure { err ->
                                        serverRunning = false
                                        serverMsg = err.message ?: "Tap Update OpenCode below first"
                                    }
                                } else {
                                    OpenCodeConfigStore.stopLocalServer()
                                    serverRunning = false
                                    serverMsg = "Local server stopped"
                                }
                            },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onContinueAnyway,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.verifyGreen,
                        contentColor = Color(0xFF0B2E16),
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Launch NH OpenCode Studio ->", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Refresh status",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.accentTerracotta,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onRefreshLoginStatus() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    if (!isInstallingAgy) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onInstallAgyCli() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Update OpenCode (Bionic)", fontSize = 12.sp, color = palette.textSecondary)
                        }
                    }
                }
            }
        } else {
            // GitHub Token Card
            

Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.bgElevated,
                border = BorderStroke(1.dp, palette.borderSubtle),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    OutlinedTextField(
                        value = ghTokenInput,
                        onValueChange = { ghTokenInput = it },
                        label = { Text("GitHub Classic Token (ghp_...)") },
                        placeholder = { Text("ghp_xxxxxxxxxxxxxxxxxxxx") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onVerifyGitHub(ghTokenInput) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = if (connections.isGitHubConnected) "Update GitHub (@${connections.githubUsername})" else "Connect GitHub",
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }

        if (!hasOverlayPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    runCatching {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(42.dp),
            ) {
                Text(
                    text = "Allow Popup Over Other Apps (YouTube/BG)",
                    fontSize = 12.5.sp,
                    color = palette.accentTerracotta,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        if (!isBatteryUnrestricted) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    runCatching {
                        val intent = Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(42.dp),
            ) {
                Text(
                    text = "Allow Unrestricted Background Run (Recommended)",
                    fontSize = 12.5.sp,
                    color = palette.textPrimary,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = if (connections.runtimeInstalled && connections.agyLoggedIn) "Open Chat Workspace ->" else "Continue to Chat anyway",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = if (connections.runtimeInstalled && connections.agyLoggedIn) palette.accentTerracotta else palette.textSecondary,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { onContinueAnyway() }
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun SetupStepCard(
    stepNumber: Int,
    title: String,
    subtitle: String,
    isDone: Boolean,
    isActive: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = LocalClaudePalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.bgElevated,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isDone -> palette.statusGreen.copy(alpha = 0.45f)
                isActive -> palette.accentTerracotta.copy(alpha = 0.55f)
                else -> palette.borderSubtle
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDone -> palette.statusGreen
                                isActive -> palette.accentTerracotta
                                else -> palette.bgSurface
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isDone) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    } else {
                        Text(
                            text = stepNumber.toString(),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) Color.White else palette.textSecondary,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                    )
                }
            }

            AnimatedVisibility(
                visible = isActive,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    content()
                }
            }
        }
    }
}
