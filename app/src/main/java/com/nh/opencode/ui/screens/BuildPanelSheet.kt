package com.nh.opencode.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.model.GitHubArtifactItem
import com.nh.opencode.model.GitHubRepo
import com.nh.opencode.model.GitHubWorkflowRun
import com.nh.opencode.ui.theme.LocalClaudePalette
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildPanelBottomSheet(
    repos: List<GitHubRepo>,
    selectedRepo: GitHubRepo?,
    runs: List<GitHubWorkflowRun>,
    artifacts: List<GitHubArtifactItem>,
    isLoadingBuilds: Boolean,
    isTriggeringBuild: Boolean,
    isDownloadingApk: Boolean,
    onDismiss: () -> Unit,
    onSelectRepo: (GitHubRepo) -> Unit,
    onRefreshBuilds: () -> Unit,
    onTriggerBuild: () -> Unit,
    onAutoFixRun: (Long) -> Unit,
    onCopyRunLog: (Long) -> Unit = {},
    onDownloadApk: (GitHubArtifactItem) -> Unit,
) {
    val palette = LocalClaudePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val hasActiveRun = runs.any { it.status == "queued" || it.status == "in_progress" }
    LaunchedEffect(hasActiveRun, selectedRepo?.id) {
        if (hasActiveRun) {
            delay(5000)
            onRefreshBuilds()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgElevated,
    ) {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.84f).padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Terminal, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(text = "GitHub Linux Build Server", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                        Text(text = "Ubuntu Runner • APK Build & AI Auto-Fix", fontSize = 12.sp, color = palette.textSecondary)
                    }
                }
                IconButton(onClick = onRefreshBuilds) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = palette.textSecondary)
                }
            }

            Spacer(Modifier.height(10.dp))

            if (repos.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repos.forEach { repo ->
                        val active = repo.id == selectedRepo?.id
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) palette.accentTerracotta else palette.bgSurface,
                            border = BorderStroke(1.dp, if (active) palette.accentTerracotta else palette.borderSubtle),
                            modifier = Modifier.clickable {
                                onSelectRepo(repo)
                                onRefreshBuilds()
                            },
                        ) {
                            Text(
                                text = repo.name,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (active) Color.White else palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Button(
                onClick = onTriggerBuild,
                enabled = !isTriggeringBuild && selectedRepo != null,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                modifier = Modifier.fillMaxWidth().height(46.dp),
            ) {
                if (isTriggeringBuild) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text = "Trigger Ubuntu Linux APK Build", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                }
            }

            if (artifacts.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                val firstArt = artifacts.first()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.diffAddedBg,
                    border = BorderStroke(1.dp, palette.statusGreen.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = firstArt.name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.diffAddedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(text = "Ready to install on Android", fontSize = 11.5.sp, color = palette.textSecondary)
                        }
                        Button(
                            onClick = { onDownloadApk(firstArt) },
                            enabled = !isDownloadingApk,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.statusGreen),
                        ) {
                            if (isDownloadingApk) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Install APK", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = palette.borderSubtle)
            Spacer(Modifier.height(10.dp))
            Text(text = "RECENT LINUX BUILDS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary, modifier = Modifier.padding(bottom = 8.dp))

            if (isLoadingBuilds && runs.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accentTerracotta)
                }
            } else if (runs.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(text = "No Linux builds yet for this repo.", fontSize = 13.sp, color = palette.textSecondary)
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(runs, key = { it.id }) { run ->
                        val isRunning = run.status != "completed"
                        val isSuccess = run.conclusion == "success"
                        val isFailed = run.status == "completed" && !isSuccess

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.bgPrimary,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    when {
                                        isRunning -> CircularProgressIndicator(color = palette.accentTerracotta, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                        isSuccess -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.statusGreen, modifier = Modifier.size(20.dp))
                                        else -> Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = palette.diffRemovedText, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(text = run.name, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(text = "${run.branch} • ${if (isRunning) run.status else (run.conclusion ?: "done")}", fontSize = 11.5.sp, color = palette.textSecondary)
                                    }
                                }
                                if (isFailed) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.bgSurface,
                                            border = BorderStroke(1.dp, palette.borderSubtle),
                                            modifier = Modifier.clickable { onCopyRunLog(run.id) },
                                        ) {
                                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Log", tint = palette.textSecondary, modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(text = "Log", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.accentSoft,
                                            border = BorderStroke(1.dp, palette.accentTerracotta.copy(alpha = 0.5f)),
                                            modifier = Modifier.clickable { onAutoFixRun(run.id) },
                                        ) {
                                            Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(text = "Auto-Fix", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.accentTerracotta)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
