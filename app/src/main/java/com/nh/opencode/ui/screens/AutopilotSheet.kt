package com.nh.opencode.ui.screens

import android.util.Base64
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.model.GitHubRepo
import com.nh.opencode.model.ReleaseSigningVault
import com.nh.opencode.ui.theme.LocalClaudePalette
import com.nh.opencode.util.PromptArchitect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutopilotSetupBottomSheet(
    prompt: String,
    workspaceRoot: String,
    repos: List<GitHubRepo>,
    selectedRepo: GitHubRepo?,
    savedVault: ReleaseSigningVault,
    isGitHubConnected: Boolean,
    onDismiss: () -> Unit,
    onStartAutopilot: (
        projectName: String,
        localFolderPath: String,
        createNewRepo: Boolean,
        isPrivateRepo: Boolean,
        isReleaseBuild: Boolean,
        targetExistingRepo: GitHubRepo?,
        includeStandardWorkflow: Boolean,
        vault: ReleaseSigningVault,
        autoStructurePrompt: Boolean,
    ) -> Unit,
) {
    val palette = LocalClaudePalette.current
    val context = LocalContext.current
    val suggestedName = remember(prompt) { PromptArchitect.suggestSmartProjectSlug(prompt) }

    var projectName by remember(prompt) { mutableStateOf(suggestedName) }
    var customParentDir by remember { mutableStateOf(workspaceRoot.trimEnd('/')) }
    var createNewRepo by remember { mutableStateOf(true) }
    var isPrivateRepo by remember { mutableStateOf(false) }
    var isReleaseBuild by remember { mutableStateOf(false) }
    var chosenRepo by remember(selectedRepo, repos) { mutableStateOf(selectedRepo ?: repos.firstOrNull()) }
    var includeWorkflow by remember { mutableStateOf(true) }
    var autoStructurePrompt by remember { mutableStateOf(true) }
    var showBlueprintPreview by remember { mutableStateOf(false) }
    var expandSecrets by remember { mutableStateOf(false) }

    // Encrypted Secrets & Release Keystore Vault state (pre-filled from saved vault)
    var ksName by remember { mutableStateOf(savedVault.keystoreFileName) }
    var ksBase64 by remember { mutableStateOf(savedVault.keystoreBase64) }
    var keyAlias by remember { mutableStateOf(savedVault.keyAlias) }
    var storePass by remember { mutableStateOf(savedVault.storePassword) }
    var keyPass by remember { mutableStateOf(savedVault.keyPassword) }
    var gsName by remember { mutableStateOf(savedVault.googleServicesFileName) }
    var gsBase64 by remember { mutableStateOf(savedVault.googleServicesBase64) }
    var extraSecrets by remember { mutableStateOf(savedVault.extraSecretsRaw) }

    val keystorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
                ksBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                ksName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "release.jks"
            }
        }
    }

    val googleServicesPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
                gsBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                gsName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "google-services.json"
            }
        }
    }

    val cleanSlug = projectName.trim().replace(Regex("[^A-Za-z0-9_-]"), "-").trim('-').ifBlank { "NHApp" }
    val resolvedFolder = "$customParentDir/$cleanSlug"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.bgElevated,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Autopilot Build Pipeline",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Generate -> Secrets -> GitHub -> Build -> Auto-Fix -> Install",
                    fontSize = 12.sp,
                    color = palette.textSecondary,
                )
            }

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = projectName,
                onValueChange = { projectName = it },
                label = { Text("Project / GitHub Repo Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = customParentDir,
                onValueChange = { customParentDir = it },
                label = { Text("Local Save Folder") },
                leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(18.dp)) },
                supportingText = {
                    Text(
                        text = "Full path: $resolvedFolder",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.textSecondary,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(10.dp))

            // Create New Repo vs Use Existing Repo
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.bgSurface,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf(true to "Create New Repo", false to "Existing Repo").forEach { (isNew, label) ->
                        val active = createNewRepo == isNew
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) palette.bgElevated else Color.Transparent)
                                .clickable { createNewRepo = isNew }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) palette.textPrimary else palette.textSecondary,
                            )
                        }
                    }
                }
            }

            // Public / Private Repo Visibility Toggle (when creating new repo)
            if (createNewRepo) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.bgSurface,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf(false to "Public Repo", true to "Private Repo").forEach { (priv, label) ->
                            val active = isPrivateRepo == priv
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) palette.bgElevated else Color.Transparent)
                                    .clickable { isPrivateRepo = priv }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = if (priv) Icons.Rounded.Lock else Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = if (active) palette.accentTerracotta else palette.textSecondary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) palette.textPrimary else palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            } else if (repos.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    repos.take(5).forEach { repo ->
                        val active = chosenRepo?.id == repo.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) palette.accentSoft else palette.bgSurface,
                            border = BorderStroke(1.dp, if (active) palette.accentTerracotta else palette.borderSubtle),
                            modifier = Modifier.fillMaxWidth().clickable { chosenRepo = repo },
                        ) {
                            Text(
                                text = repo.fullName,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Debug APK vs Signed Release APK Toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.bgSurface,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf(false to "Debug APK", true to "Signed Release APK").forEach { (rel, label) ->
                        val active = isReleaseBuild == rel
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) palette.bgElevated else Color.Transparent)
                                .clickable {
                                    isReleaseBuild = rel
                                    if (rel) expandSecrets = true
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) palette.accentTerracotta else palette.textSecondary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Collapsible Secrets & Release Keystore Vault Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.bgSurface,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { expandSecrets = !expandSecrets },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(7.dp))
                            Column {
                                Text("Secrets & Release Signing Vault", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Text(
                                    text = buildString {
                                        append(if (gsBase64.isNotBlank()) "Firebase Ready" else "Firebase optional")
                                        append(" • ")
                                        append(if (ksBase64.isNotBlank()) "Keystore Ready" else "Keystore optional")
                                    },
                                    fontSize = 11.sp,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                        Icon(
                            imageVector = if (expandSecrets) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = palette.textSecondary,
                        )
                    }

                    AnimatedVisibility(
                        visible = expandSecrets,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Uploaded encrypted to GitHub Actions Secrets — never committed to Git.",
                                fontSize = 11.sp,
                                color = palette.textSecondary,
                            )

                            OutlinedButton(
                                onClick = { googleServicesPicker.launch(arrayOf("*/*")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = if (gsBase64.isNotBlank()) Icons.Rounded.Check else Icons.Rounded.UploadFile,
                                    contentDescription = null,
                                    tint = if (gsBase64.isNotBlank()) palette.statusGreen else palette.accentTerracotta,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (gsBase64.isNotBlank()) "Firebase: $gsName" else "Pick google-services.json (Optional)",
                                    fontSize = 12.5.sp,
                                    color = palette.textPrimary,
                                )
                            }

                            OutlinedButton(
                                onClick = { keystorePicker.launch(arrayOf("*/*")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = if (ksBase64.isNotBlank()) Icons.Rounded.Check else Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = if (ksBase64.isNotBlank()) palette.statusGreen else palette.accentTerracotta,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (ksBase64.isNotBlank()) "Keystore: $ksName" else "Pick Release Keystore (.jks / .keystore)",
                                    fontSize = 12.5.sp,
                                    color = palette.textPrimary,
                                )
                            }

                            OutlinedTextField(
                                value = keyAlias,
                                onValueChange = { keyAlias = it },
                                label = { Text("Key Alias") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = storePass,
                                    onValueChange = { storePass = it },
                                    label = { Text("Store Pass") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = keyPass,
                                    onValueChange = { keyPass = it },
                                    label = { Text("Key Pass") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            OutlinedTextField(
                                value = extraSecrets,
                                onValueChange = { extraSecrets = it },
                                label = { Text("Extra Secrets (KEY=VALUE per line)") },
                                placeholder = { Text("API_KEY=your_secret_here") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Standard Android Build Workflow",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Auto-add .github/workflows/build-apk.yml (Debug & Release)",
                        fontSize = 11.5.sp,
                        color = palette.textSecondary,
                    )
                }
                Switch(
                    checked = includeWorkflow,
                    onCheckedChange = { includeWorkflow = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.accentTerracotta),
                )
            }

            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.bgSurface,
                border = BorderStroke(1.dp, if (autoStructurePrompt) palette.accentTerracotta.copy(alpha = 0.45f) else palette.borderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Structure Prompt (Zero-Error Blueprint)",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "Wraps any prompt into Attempt-1 safe Compose architecture",
                                fontSize = 11.sp,
                                color = palette.textSecondary,
                            )
                        }
                        Switch(
                            checked = autoStructurePrompt,
                            onCheckedChange = { autoStructurePrompt = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.accentTerracotta),
                        )
                    }
                    if (autoStructurePrompt) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (showBlueprintPreview) "Hide Structured Blueprint ▲" else "Preview Structured Blueprint ▼",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.accentTerracotta,
                            modifier = Modifier.clickable { showBlueprintPreview = !showBlueprintPreview },
                        )
                        if (showBlueprintPreview) {
                            Spacer(Modifier.height(6.dp))
                            val previewSlug = projectName.trim().replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { suggestedName }
                            val previewText = remember(prompt, previewSlug) {
                                PromptArchitect.buildStructuredBlueprint(prompt, previewSlug)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.bgElevated,
                                border = BorderStroke(1.dp, palette.borderSubtle),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = previewText.take(1200),
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (!isGitHubConnected) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.diffRemovedBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Connect GitHub Classic Token first (Setup -> GitHub Token) so Autopilot can upload & build APK.",
                        fontSize = 12.sp,
                        color = palette.diffRemovedText,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = {
                    val vault = ReleaseSigningVault(
                        keystoreFileName = ksName,
                        keystoreBase64 = ksBase64,
                        keyAlias = keyAlias.trim(),
                        storePassword = storePass.trim(),
                        keyPassword = keyPass.trim(),
                        googleServicesFileName = gsName,
                        googleServicesBase64 = gsBase64,
                        extraSecretsRaw = extraSecrets.trim(),
                    )
                    onStartAutopilot(
                        cleanSlug,
                        resolvedFolder,
                        createNewRepo,
                        isPrivateRepo,
                        isReleaseBuild,
                        chosenRepo,
                        includeWorkflow,
                        vault,
                        autoStructurePrompt,
                    )
                },
                enabled = isGitHubConnected,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isReleaseBuild) "Start Signed Release Autopilot" else "Start Full Autopilot Build",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun suggestProjectSlug(prompt: String): String {
    val words = prompt
        .replace(Regex("[^A-Za-z0-9\\s]"), " ")
        .split(Regex("\\s+"))
        .filter { it.length >= 3 && it.lowercase() !in setOf("make", "create", "build", "app", "android", "please", "with", "for", "ek", "banao", "karo", "mera", "mujhe") }
        .take(2)
    val base = words.joinToString("") { w -> w.replaceFirstChar { it.uppercase() } }
    return if (base.isNotBlank()) "${base}App" else "NHAutoApp"
}
