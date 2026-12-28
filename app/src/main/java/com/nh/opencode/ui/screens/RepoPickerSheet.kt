package com.nh.opencode.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.model.GitHubRepo
import com.nh.opencode.model.GitHubTreeItem
import com.nh.opencode.model.WorkspaceMode
import com.nh.opencode.ui.theme.LocalClaudePalette
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoPickerBottomSheet(
    workspaceMode: WorkspaceMode,
    selectedLocalPath: String,
    repos: List<GitHubRepo>,
    selectedRepo: GitHubRepo?,
    currentPath: String,
    treeItems: List<GitHubTreeItem>,
    isLoadingRepos: Boolean,
    isLoadingTree: Boolean,
    onDismiss: () -> Unit,
    onRefreshRepos: () -> Unit,
    onSelectRepo: (GitHubRepo) -> Unit,
    onSyncRepoFresh: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onAttachFile: (GitHubTreeItem) -> Unit,
    onSelectLocalPath: (String) -> Unit,
) {
    val palette = LocalClaudePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by remember { mutableIntStateOf(if (workspaceMode == WorkspaceMode.LOCAL) 1 else 0) }
    var browsingLocalDir by remember { mutableStateOf(selectedLocalPath.ifBlank { "/sdcard/NHOpenCode" }) }
    var showNewFolderDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgElevated,
    ) {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.84f).padding(horizontal = 16.dp)) {
            Text(
                text = "Workspace Switcher",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                modifier = Modifier.padding(bottom = 10.dp),
            )

            // 2-Tab Switcher: GitHub Repo | Local Workspace
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.bgSurface,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("GitHub Repo", "Local Folder").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) palette.bgElevated else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(vertical = 9.dp),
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

            Spacer(Modifier.height(10.dp))

            if (selectedTab == 0) {
                // TAB 1: GITHUB REPO MODE
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = "Select GitHub Repository", fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
                    Row {
                        if (selectedRepo != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.accentSoft,
                                modifier = Modifier.clickable { onSyncRepoFresh() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sync Latest", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.accentTerracotta)
                                }
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        IconButton(onClick = onRefreshRepos, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (isLoadingRepos) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.accentTerracotta, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    }
                } else if (repos.isEmpty()) {
                    Text(
                        text = "No repositories loaded. Connect your GitHub token or tap refresh.",
                        fontSize = 13.sp,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        repos.forEach { repo ->
                            val active = repo.id == selectedRepo?.id
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (active) palette.accentTerracotta else palette.bgSurface,
                                border = BorderStroke(1.dp, if (active) palette.accentTerracotta else palette.borderSubtle),
                                modifier = Modifier.clickable { onSelectRepo(repo) },
                            ) {
                                Text(
                                    text = repo.name,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (active) Color.White else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }

                if (selectedRepo != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        if (currentPath.isNotBlank()) {
                            IconButton(onClick = onNavigateUp, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Up", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(text = "${selectedRepo.fullName} / ${currentPath.ifBlank { selectedRepo.defaultBranch }}", fontSize = 12.sp, color = palette.textSecondary)
                    }
                    HorizontalDivider(color = palette.borderSubtle)
                    if (isLoadingTree) {
                        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = palette.accentTerracotta)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(treeItems) { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable { if (item.type == "dir") onOpenFolder(item.path) else onAttachFile(item) }
                                        .padding(vertical = 12.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (item.type == "dir") Icons.Rounded.Folder else Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = if (item.type == "dir") palette.accentTerracotta else palette.textSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(text = item.name, fontSize = 14.sp, color = palette.textPrimary)
                                }
                                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            } else {
                // TAB 2: LOCAL WORKSPACE FOLDER BROWSER (/sdcard/...)
                val quickDirs = listOf(
                    "NHOpenCode" to "/sdcard/NHOpenCode",
                    "Download" to "/sdcard/Download",
                    "Documents" to "/sdcard/Documents",
                    "Internal Storage" to "/sdcard",
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickDirs.forEach { (label, path) ->
                        val active = browsingLocalDir == path
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) palette.accentTerracotta else palette.bgSurface,
                            border = BorderStroke(1.dp, if (active) palette.accentTerracotta else palette.borderSubtle),
                            modifier = Modifier.clickable {
                                File(path).mkdirs()
                                browsingLocalDir = path
                            },
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (active) Color.White else palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                val currentDirFile = remember(browsingLocalDir) { File(browsingLocalDir).apply { if (!exists() && browsingLocalDir.contains("NHOpenCode")) mkdirs() } }
                val subDirs = remember(browsingLocalDir, showNewFolderDialog) {
                    currentDirFile.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") }?.sortedBy { it.name.lowercase() } ?: emptyList()
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (browsingLocalDir != "/sdcard" && currentDirFile.parent != null) {
                            IconButton(
                                onClick = { browsingLocalDir = currentDirFile.parent ?: "/sdcard" },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Up", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(text = browsingLocalDir, fontSize = 12.sp, color = palette.textSecondary, maxLines = 1)
                    }
                    IconButton(onClick = { showNewFolderDialog = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New Folder", tint = palette.accentTerracotta, modifier = Modifier.size(20.dp))
                    }
                }

                HorizontalDivider(color = palette.borderSubtle)

                LazyColumn(modifier = Modifier.weight(1f)) {
                    if (subDirs.isEmpty()) {
                        item {
                            Text(
                                text = "No subfolders here. Tap 'Use This Local Folder' below to work in this folder.",
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(vertical = 16.dp),
                            )
                        }
                    } else {
                        items(subDirs, key = { it.absolutePath }) { dir ->
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clickable { browsingLocalDir = dir.absolutePath }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(text = dir.name, fontSize = 14.sp, color = palette.textPrimary)
                            }
                            HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.5f))
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = { onSelectLocalPath(browsingLocalDir) },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                    modifier = Modifier.fillMaxWidth().height(48.dp).padding(bottom = 6.dp),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Use This Local Folder", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Create Project Folder", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = folderName.trim()
                        if (clean.isNotBlank()) {
                            val created = File(browsingLocalDir, clean).apply { mkdirs() }
                            browsingLocalDir = created.absolutePath
                        }
                        showNewFolderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                ) { Text("Create", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }
}
