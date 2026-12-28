package com.nh.opencode.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import com.nh.opencode.ui.components.DeleteRepoConfirmDialog
import com.nh.opencode.ui.components.RepoDiagramSheet
import com.nh.opencode.ui.components.RepoIngestSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.model.GitHubRepo
import com.nh.opencode.model.WorkspaceMode
import com.nh.opencode.ui.components.WarmCapsuleIconButton
import com.nh.opencode.ui.components.WarmHeaderCapsule
import com.nh.opencode.ui.components.WarmMenuCircleButton
import com.nh.opencode.ui.theme.LocalClaudePalette
import java.io.File

@Composable
fun ProjectsTabView(
    repos: List<GitHubRepo>,
    selectedRepo: GitHubRepo?,
    isGitHubConnected: Boolean,
    isLoadingRepos: Boolean,
    workspaceMode: WorkspaceMode,
    selectedLocalPath: String,
    onOpenDrawer: () -> Unit,
    onRefreshRepos: () -> Unit,
    onOpenRepoInChat: (GitHubRepo) -> Unit,
    onOpenRepoPicker: () -> Unit,
    onOpenConnectScreen: () -> Unit,
    onStartNewProjectPrompt: (String) -> Unit,
    githubToken: String = "",
    onSendPromptToChat: (String) -> Unit = {},
    onShowStatus: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalClaudePalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showSearch by remember { mutableStateOf(false) }
    var diagramRepo by remember { mutableStateOf<GitHubRepo?>(null) }
    var ingestRepo by remember { mutableStateOf<GitHubRepo?>(null) }
    var deleteRepo by remember { mutableStateOf<GitHubRepo?>(null) }
    var query by remember { mutableStateOf("") }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var newProjectPrompt by remember { mutableStateOf("") }

    val filteredRepos = remember(repos, query) {
        if (query.isBlank()) repos
        else repos.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.fullName.contains(query, ignoreCase = true)
        }
    }

    val solidPillBg = if (palette.isDark) Color(0xFFF3F2EC) else Color(0xFF141413)
    val solidPillContent = if (palette.isDark) Color(0xFF141413) else Color.White

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgPrimary)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar matching NH Antigravity Warm-Paper style
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                WarmMenuCircleButton(onClick = onOpenDrawer)
                WarmHeaderCapsule {
                    WarmCapsuleIconButton(
                        icon = if (showSearch) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = "Search repos",
                        active = showSearch,
                        onClick = {
                            showSearch = !showSearch
                            if (!showSearch) query = ""
                        },
                    )
                    WarmCapsuleIconButton(
                        icon = Icons.Outlined.UploadFile,
                        contentDescription = "Workspace & Files",
                        onClick = onOpenRepoPicker,
                    )
                    WarmCapsuleIconButton(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = "Refresh repositories",
                        onClick = onRefreshRepos,
                    )
                }
            }

            Text(
                text = "Projects",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )

            Spacer(Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = palette.bgElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (showSearch) {
                        item {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = { Text("Search GitHub repositories...", fontSize = 13.5.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Active Local Workspace Card
                    item {
                        Surface(
                            onClick = onOpenRepoPicker,
                            shape = RoundedCornerShape(18.dp),
                            color = palette.bgSurface,
                            border = BorderStroke(
                                width = if (workspaceMode == WorkspaceMode.LOCAL) 1.2.dp else 0.7.dp,
                                color = if (workspaceMode == WorkspaceMode.LOCAL) palette.accentTerracotta else palette.borderSubtle,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = null,
                                    tint = palette.accentTerracotta,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Local Folder · ${File(selectedLocalPath).name.ifBlank { "NHOpenCode" }}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = selectedLocalPath,
                                        fontSize = 11.5.sp,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "Browse",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accentTerracotta,
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "GitHub Repositories (${filteredRepos.size})",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textSecondary,
                            )
                            if (isGitHubConnected) {
                                Text(
                                    text = "Tap to open in Chat",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.accentTerracotta,
                                )
                            }
                        }
                    }

                    if (!isGitHubConnected) {
                        item {
                            Surface(
                                onClick = onOpenConnectScreen,
                                shape = RoundedCornerShape(18.dp),
                                color = palette.bgSurface,
                                border = BorderStroke(0.8.dp, palette.borderSubtle),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Text(
                                        text = "Connect GitHub to sync your repositories",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Tap here to add your GitHub token in Antigravity Setup & GitHub.",
                                        fontSize = 12.5.sp,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }
                    } else if (isLoadingRepos && filteredRepos.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = palette.accentTerracotta,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    } else if (filteredRepos.isEmpty()) {
                        item {
                            Text(
                                text = if (query.isBlank()) "No repositories found. Tap Refresh above." else "No repositories match \"$query\".",
                                fontSize = 13.5.sp,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(vertical = 18.dp),
                            )
                        }
                    } else {
                        items(filteredRepos, key = { it.id }) { repo ->
                            val isSelected = selectedRepo?.fullName == repo.fullName
                            Surface(
                                onClick = { onOpenRepoInChat(repo) },
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) palette.accentSoft else palette.bgElevated,
                                border = BorderStroke(
                                    width = if (isSelected) 1.2.dp else 0.7.dp,
                                    color = if (isSelected) palette.accentTerracotta.copy(alpha = 0.65f) else palette.borderSubtle,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (repo.isPrivate) Icons.Outlined.Lock else Icons.Outlined.Public,
                                        contentDescription = null,
                                        tint = if (isSelected) palette.accentTerracotta else palette.textPrimary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = repo.name,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (repo.isPrivate) {
                                                    palette.accentTerracotta.copy(alpha = 0.14f)
                                                } else {
                                                    palette.statusGreen.copy(alpha = 0.14f)
                                                },
                                            ) {
                                                Text(
                                                    text = if (repo.isPrivate) "Private" else "Public",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (repo.isPrivate) palette.accentTerracotta else palette.statusGreen,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = "${repo.owner} · ${repo.defaultBranch}",
                                            fontSize = 12.sp,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    var menuExpanded by remember(repo.id) { mutableStateOf(false) }
                                    Box {
                                        IconButton(
                                            onClick = { menuExpanded = true },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.MoreVert,
                                                contentDescription = "Repository options",
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                            containerColor = palette.bgElevated,
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Architecture Diagram (GitDiagram)", fontSize = 13.sp, color = palette.textPrimary) },
                                                leadingIcon = { Icon(Icons.Outlined.AccountTree, contentDescription = null, tint = Color(0xFF4F46E5), modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    menuExpanded = false
                                                    diagramRepo = repo
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("AI Repo Digest (GitIngest)", fontSize = 13.sp, color = palette.textPrimary) },
                                                leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    menuExpanded = false
                                                    ingestRepo = repo
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Copy GitHub URL", fontSize = 13.sp, color = palette.textPrimary) },
                                                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    menuExpanded = false
                                                    clipboard.setText(AnnotatedString("https://github.com/${repo.fullName}"))
                                                    onShowStatus("Copied https://github.com/${repo.fullName}")
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Open in Browser", fontSize = 13.sp, color = palette.textPrimary) },
                                                leadingIcon = { Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    menuExpanded = false
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${repo.fullName}")))
                                                    }
                                                },
                                            )
                                            HorizontalDivider(color = palette.borderSubtle)
                                            DropdownMenuItem(
                                                text = { Text("Delete Repository", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFDC2626)) },
                                                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    menuExpanded = false
                                                    deleteRepo = repo
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Solid ink "+ New project" FAB matching NH Antigravity screenshot
        Surface(
            onClick = { showNewProjectDialog = true },
            shape = RoundedCornerShape(24.dp),
            color = solidPillBg,
            shadowElevation = 5.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = solidPillContent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "New project",
                    color = solidPillContent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    if (showNewProjectDialog) {
        AlertDialog(
            onDismissRequest = { showNewProjectDialog = false },
            containerColor = palette.bgElevated,
            title = {
                Text(
                    text = "New Autopilot App Project",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Describe the Android app you want NH OpenCode to generate, push to GitHub, and auto-build:",
                        fontSize = 12.5.sp,
                        color = palette.textSecondary,
                    )
                    OutlinedTextField(
                        value = newProjectPrompt,
                        onValueChange = { newProjectPrompt = it },
                        placeholder = { Text("e.g., Scientific Calculator with history & dark mode") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val p = newProjectPrompt.trim().ifBlank { "Build a modern Kotlin Jetpack Compose Android app" }
                        newProjectPrompt = ""
                        showNewProjectDialog = false
                        onStartNewProjectPrompt(p)
                    }
                ) {
                    Text("Start Autopilot", color = palette.accentTerracotta, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewProjectDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            },
        )
    }

    diagramRepo?.let { repo ->
        RepoDiagramSheet(
            repo = repo,
            githubToken = githubToken,
            localWorkspaceRoot = selectedLocalPath,
            onDismiss = { diagramRepo = null },
            onAskAiAboutFile = { filePath, code ->
                val msg = buildString {
                    appendLine("Explain and review `$filePath` from ${repo.fullName}:")
                    appendLine()
                    appendLine("```")
                    appendLine(code.take(12_000))
                    append("```")
                }
                onSendPromptToChat(msg)
            },
        )
    }

    ingestRepo?.let { repo ->
        RepoIngestSheet(
            repo = repo,
            githubToken = githubToken,
            localWorkspaceRoot = selectedLocalPath,
            onDismiss = { ingestRepo = null },
            onSendDigestToChat = { digestPrompt -> onSendPromptToChat(digestPrompt) },
            onShowToast = onShowStatus,
        )
    }

    deleteRepo?.let { repo ->
        DeleteRepoConfirmDialog(
            repo = repo,
            githubToken = githubToken,
            localWorkspaceRoot = selectedLocalPath,
            onDismiss = { deleteRepo = null },
            onDeleted = { msg ->
                deleteRepo = null
                onShowStatus(msg)
                onRefreshRepos()
            },
        )
    }
}
