package com.nh.opencode.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.model.AgyModelOption
import com.nh.opencode.model.AttachedFile
import com.nh.opencode.model.GitHubRepo
import com.nh.opencode.ui.theme.LocalClaudePalette

@Composable
fun ClaudeComposerBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    attachedFiles: List<AttachedFile>,
    onRemoveAttachedFile: (String) -> Unit,
    repos: List<GitHubRepo>,
    isGitHubConnected: Boolean,
    availableModels: List<AgyModelOption>,
    selectedModel: AgyModelOption,
    isFetchingModels: Boolean,
    onSelectModel: (AgyModelOption) -> Unit,
    onFetchModelsClick: () -> Unit,
    onMentionRepoSelect: (GitHubRepo, Boolean) -> Unit,
    onConnectGitHubClick: () -> Unit,
    isProcessing: Boolean,
    onAttachClick: () -> Unit,
    onSendClick: () -> Unit,
    onStopClick: () -> Unit,
    activeThemeLabel: String = "",
    activeBackendLabel: String = "",
    onOpenThemeStudio: () -> Unit = {},
    onOpenBackendStudio: () -> Unit = {},
    onEnhancePromptClick: () -> Unit = {},
    onOpenUiDoctor: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalClaudePalette.current
    var showModelMenu by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = if (isProcessing) palette.accentTerracotta.copy(alpha = 0.7f) else palette.borderSubtle,
        animationSpec = tween(350),
        label = "composer_border",
    )

    val mentionQuery = remember(inputText) {
        val lastAt = inputText.lastIndexOf('@')
        if (lastAt >= 0) {
            val beforeOk = lastAt == 0 || inputText[lastAt - 1].isWhitespace()
            val after = inputText.substring(lastAt + 1)
            if (beforeOk && !after.contains(' ') && !after.contains('\n')) after else null
        } else null
    }

    val filteredRepos = remember(mentionQuery, repos) {
        if (mentionQuery == null) emptyList()
        else if (mentionQuery.isBlank()) repos
        else repos.filter {
            it.name.contains(mentionQuery, ignoreCase = true) ||
                it.fullName.contains(mentionQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (mentionQuery != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.bgElevated,
                border = BorderStroke(1.dp, palette.borderSubtle),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Text(
                        text = if (isGitHubConnected) "GitHub Repositories (@)" else "Connect GitHub for @repos",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                    if (!isGitHubConnected) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onConnectGitHubClick() }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Tap to connect GitHub Classic Token",
                                fontSize = 13.sp,
                                color = palette.accentTerracotta,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    } else if (filteredRepos.isEmpty()) {
                        Text(
                            text = if (repos.isEmpty()) "Loading repositories..." else "No matching repo for '@$mentionQuery'",
                            fontSize = 12.5.sp,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 190.dp)) {
                            items(filteredRepos, key = { it.id }) { repo ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val lastAt = inputText.lastIndexOf('@')
                                            val prefix = if (lastAt >= 0) inputText.substring(0, lastAt) else inputText
                                            onInputChange("${prefix}@${repo.name} ")
                                            onMentionRepoSelect(repo, false)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(text = repo.name, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary, maxLines = 1)
                                            Text(text = "${repo.fullName} • ${repo.defaultBranch}", fontSize = 11.sp, color = palette.textSecondary, maxLines = 1)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.bgSurface,
                                        modifier = Modifier.clickable {
                                            val lastAt = inputText.lastIndexOf('@')
                                            val prefix = if (lastAt >= 0) inputText.substring(0, lastAt) else inputText
                                            onInputChange("${prefix}@${repo.name} ")
                                            onMentionRepoSelect(repo, true)
                                        },
                                    ) {
                                        Text(
                                            text = "Files",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.accentTerracotta,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Smart Live UI Design & Backend Pills (auto-show on pasted/app prompts or when locked)
        if (inputText.trim().length >= 24 || activeThemeLabel.isNotBlank() || activeBackendLabel.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (activeThemeLabel.isNotBlank()) Color(0xFFEC4899).copy(alpha = 0.14f) else palette.bgElevated,
                    border = BorderStroke(
                        1.dp,
                        if (activeThemeLabel.isNotBlank()) Color(0xFFEC4899) else palette.borderSubtle,
                    ),
                    modifier = Modifier.clickable { onOpenThemeStudio() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = Color(0xFFEC4899),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (activeThemeLabel.isNotBlank()) "UI: $activeThemeLabel" else "UI: Preview 25 Themes",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            maxLines = 1,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (activeBackendLabel.isNotBlank()) Color(0xFF0EA5E9).copy(alpha = 0.14f) else palette.bgElevated,
                    border = BorderStroke(
                        1.dp,
                        if (activeBackendLabel.isNotBlank()) Color(0xFF0EA5E9) else palette.borderSubtle,
                    ),
                    modifier = Modifier.clickable { onOpenBackendStudio() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dns,
                            contentDescription = null,
                            tint = Color(0xFF0EA5E9),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (activeBackendLabel.isNotBlank()) "Backend: $activeBackendLabel" else "Backend: Set Server / Admin",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (attachedFiles.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                attachedFiles.forEach { file ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.bgSurface,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(text = file.fileName, fontSize = 12.sp, color = palette.textPrimary)
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove",
                                tint = palette.textSecondary,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onRemoveAttachedFile(file.path) },
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.bgElevated,
            border = BorderStroke(1.2.dp, borderColor),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = if (isProcessing) "Antigravity working..." else "Ask anything or @repo...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textSecondary,
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                        cursorBrush = SolidColor(palette.accentTerracotta),
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.bgSurface)
                                .clickable { onAttachClick() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Attach file", tint = palette.textPrimary, modifier = Modifier.size(19.dp))
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (inputText.isNotBlank()) Color(0xFF8B5CF6).copy(alpha = 0.16f)
                                    else palette.bgSurface
                                )
                                .clickable(enabled = inputText.isNotBlank() && !isProcessing) {
                                    onEnhancePromptClick()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = "Enhance Prompt",
                                tint = if (inputText.isNotBlank()) Color(0xFF8B5CF6) else palette.textSecondary,
                                modifier = Modifier.size(17.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEC4899).copy(alpha = 0.13f))
                                .clickable(enabled = !isProcessing) {
                                    onOpenUiDoctor()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Visual UI Doctor (Fix UI from Screenshot)",
                                tint = Color(0xFFEC4899),
                                modifier = Modifier.size(17.dp),
                            )
                        }

                        Box {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.bgSurface,
                                modifier = Modifier.clickable { showModelMenu = true },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = selectedModel.displayName,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary,
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Model", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }

                            DropdownMenu(
                                expanded = showModelMenu,
                                onDismissRequest = { showModelMenu = false },
                                modifier = Modifier.background(palette.bgElevated),
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isFetchingModels) {
                                                CircularProgressIndicator(
                                                    color = palette.accentTerracotta,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            } else {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(16.dp))
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (isFetchingModels) "Fetching models..." else "Fetch Live Models",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.accentTerracotta,
                                            )
                                        }
                                    },
                                    onClick = { onFetchModelsClick() }
                                )
                                HorizontalDivider(color = palette.borderSubtle)
                                availableModels.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = option.displayName,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = if (option.id == selectedModel.id) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = palette.textPrimary,
                                                )
                                                Text(text = option.subtitle, fontSize = 11.sp, color = palette.textSecondary)
                                            }
                                        },
                                        onClick = {
                                            onSelectModel(option)
                                            showModelMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isProcessing || inputText.isNotBlank()) palette.accentTerracotta
                                else palette.accentTerracotta.copy(alpha = 0.55f)
                            )
                            .clickable { if (isProcessing) onStopClick() else onSendClick() },
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(targetState = isProcessing, label = "send_stop_icon") { running ->
                            Icon(
                                imageVector = if (running) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                                contentDescription = if (running) "Stop" else "Send",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
