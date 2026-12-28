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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.model.AttachedFile
import com.nh.opencode.model.CodeArtifact
import com.nh.opencode.model.GitHubRepo
import com.nh.opencode.model.WorkspaceMode
import com.nh.opencode.ui.components.SyntaxHighlighter
import com.nh.opencode.ui.components.WarmCapsuleIconButton
import com.nh.opencode.ui.components.WarmHeaderCapsule
import com.nh.opencode.ui.components.WarmMenuCircleButton
import com.nh.opencode.ui.theme.LocalClaudePalette
import java.io.File

private data class CodeTabEntry(
    val title: String,
    val subtitle: String,
    val code: String,
    val artifact: CodeArtifact? = null,
)

@Composable
fun CodeTabView(
    selectedRepo: GitHubRepo?,
    workspaceMode: WorkspaceMode,
    selectedLocalPath: String,
    attachedFiles: List<AttachedFile>,
    sessionArtifacts: List<CodeArtifact>,
    onOpenDrawer: () -> Unit,
    onOpenRepoPicker: () -> Unit,
    onToggleTerminal: () -> Unit,
    onExportZip: () -> Unit,
    onOpenBuildSheet: () -> Unit,
    onOpenArtifact: (CodeArtifact) -> Unit,
    onCopyCode: (String) -> Unit,
    onExplainCode: (String, String) -> Unit = { _, _ -> },
    onRunPreFlight: () -> Unit = {},
    onOpenScreenFlowMap: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalClaudePalette.current
    val entries = remember(attachedFiles, sessionArtifacts) {
        val list = mutableListOf<CodeTabEntry>()
        attachedFiles.forEach { f ->
            list.add(CodeTabEntry(title = f.fileName, subtitle = f.path, code = f.content))
        }
        sessionArtifacts.forEach { a ->
            if (list.none { it.title == a.fileName && it.code == a.code }) {
                list.add(
                    CodeTabEntry(
                        title = a.fileName,
                        subtitle = a.targetFilePath ?: a.language,
                        code = a.code,
                        artifact = a,
                    )
                )
            }
        }
        list
    }

    var selectedIdx by remember(entries.size) { mutableIntStateOf(0) }
    val safeIdx = selectedIdx.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
    val activeEntry = entries.getOrNull(safeIdx)

    val workspaceTitle = if (workspaceMode == WorkspaceMode.LOCAL) {
        File(selectedLocalPath).name.ifBlank { "Local" }
    } else {
        selectedRepo?.name ?: "Select Repo"
    }

    val solidPillBg = if (palette.isDark) Color(0xFFF3F2EC) else Color(0xFF141413)
    val solidPillContent = if (palette.isDark) Color(0xFF141413) else Color.White

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgPrimary)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar matching screenshot 1232476.jpg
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
                        icon = Icons.Outlined.FolderOpen,
                        contentDescription = "Browse & Attach Files",
                        onClick = onOpenRepoPicker,
                    )
                    WarmCapsuleIconButton(
                        icon = Icons.Outlined.Terminal,
                        contentDescription = "Live Terminal",
                        onClick = onToggleTerminal,
                    )
                    WarmCapsuleIconButton(
                        icon = Icons.Outlined.Security,
                        contentDescription = "Pre-Flight Check",
                        onClick = onRunPreFlight,
                    )
                    WarmCapsuleIconButton(
                        icon = Icons.Outlined.AccountTree,
                        contentDescription = "Screen Flow Map",
                        onClick = onOpenScreenFlowMap,
                    )
                    WarmCapsuleIconButton(
                        icon = Icons.Outlined.FolderZip,
                        contentDescription = "Export ZIP",
                        onClick = onExportZip,
                    )
                }
            }

            Text(
                text = "Code",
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                ) {
                    Text(
                        text = "Workspace",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                    )
                    Spacer(Modifier.height(8.dp))

                    Surface(
                        onClick = onOpenRepoPicker,
                        shape = RoundedCornerShape(14.dp),
                        color = palette.bgSurface,
                        border = BorderStroke(0.6.dp, palette.borderSubtle),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FolderCopy,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = workspaceTitle,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (entries.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.bgCodeBlock,
                            border = BorderStroke(0.7.dp, palette.borderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = "No files open in Code Workspace",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Attach files from your GitHub repo or generate code in Chat to inspect them here.",
                                    fontSize = 12.5.sp,
                                    color = palette.textSecondary,
                                )
                                Spacer(Modifier.height(16.dp))
                                Surface(
                                    onClick = onOpenRepoPicker,
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.accentTerracotta,
                                ) {
                                    Text(
                                        text = "Browse Repo Files",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        // Horizontal file tab strip with underline indicator
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            entries.forEachIndexed { idx, entry ->
                                val isSel = idx == safeIdx
                                Column(
                                    modifier = Modifier
                                        .clickable { selectedIdx = idx }
                                        .padding(bottom = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = entry.title,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSel) palette.textPrimary else palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(if (isSel) 48.dp else 0.dp)
                                            .height(2.2.dp)
                                            .background(if (isSel) palette.textPrimary else Color.Transparent)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        if (activeEntry != null) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = palette.bgCodeBlock,
                                border = BorderStroke(0.7.dp, palette.borderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(bottom = 66.dp),
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = activeEntry.subtitle,
                                            fontSize = 11.5.sp,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoAwesome,
                                                contentDescription = "Explain in Hinglish",
                                                tint = palette.accentTerracotta,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable { onExplainCode(activeEntry.title, activeEntry.code) },
                                            )
                                            if (activeEntry.artifact != null) {
                                                Icon(
                                                    imageVector = Icons.Outlined.OpenInNew,
                                                    contentDescription = "Open & Commit",
                                                    tint = palette.accentTerracotta,
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clickable { onOpenArtifact(activeEntry.artifact) },
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = "Copy code",
                                                tint = palette.textSecondary,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable { onCopyCode(activeEntry.code) },
                                            )
                                        }
                                    }

                                    val highlighted = remember(activeEntry.code, palette) {
                                        SyntaxHighlighter.highlight(activeEntry.code, palette)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = highlighted,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.5.sp,
                                            lineHeight = 19.sp,
                                            color = palette.textPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Solid ink "+ Run / Build" FAB matching screenshot 1232476.jpg
        Surface(
            onClick = onOpenBuildSheet,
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
                    text = "Run / Build",
                    color = solidPillContent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
