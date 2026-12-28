package com.nh.opencode.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.model.AttachedFile
import com.nh.opencode.model.CodeArtifact
import com.nh.opencode.ui.theme.LocalClaudePalette

data class ScreenFlowNode(
    val title: String,
    val fileName: String,
    val roleTag: String,
    val accentColor: Color,
    val lineCount: Int,
    val routes: List<String>,
    val artifact: CodeArtifact? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenFlowMapBottomSheet(
    attachedFiles: List<AttachedFile>,
    sessionArtifacts: List<CodeArtifact>,
    onDismiss: () -> Unit,
    onOpenArtifact: (CodeArtifact) -> Unit,
) {
    val palette = LocalClaudePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val nodes = remember(attachedFiles, sessionArtifacts) {
        buildScreenFlowNodes(attachedFiles, sessionArtifacts)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgElevated,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AccountTree, contentDescription = null, tint = Color(0xFF8B5CF6), modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Visual Screen Flow Map",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                )
            }
            Text(
                text = "Auto-scanned app architecture (${nodes.size} screens & modules) — tap any node to inspect code",
                fontSize = 12.sp,
                color = palette.textSecondary,
                modifier = Modifier.padding(top = 3.dp, bottom = 14.dp),
            )

            if (nodes.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.bgSurface,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No Screen Files Scanned Yet", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                        Text(
                            text = "Generate an app in Chat or attach Kotlin screen files to see your live visual flow graph.",
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    nodes.forEachIndexed { idx, node ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.bgSurface,
                            border = BorderStroke(1.2.dp, node.accentColor.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = node.artifact != null) {
                                    node.artifact?.let {
                                        onDismiss()
                                        onOpenArtifact(it)
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(node.accentColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val icon = when (node.roleTag) {
                                        "ENTRY" -> Icons.Rounded.PhoneAndroid
                                        "SCREEN" -> Icons.Rounded.Dashboard
                                        "SETTINGS" -> Icons.Rounded.Settings
                                        "COMPONENT" -> Icons.Rounded.Widgets
                                        else -> Icons.Rounded.Code
                                    }
                                    Icon(icon, contentDescription = null, tint = node.accentColor, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = node.title,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = node.accentColor.copy(alpha = 0.15f),
                                        ) {
                                            Text(
                                                text = node.roleTag,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = node.accentColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${node.fileName} • ${node.lineCount} lines",
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (node.routes.isNotEmpty()) {
                                        Text(
                                            text = "Routes: ${node.routes.take(4).joinToString(" → ")}",
                                            fontSize = 10.5.sp,
                                            color = node.accentColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 2.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (idx < nodes.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .padding(vertical = 4.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(palette.bgSurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = palette.textSecondary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

private fun buildScreenFlowNodes(
    attachedFiles: List<AttachedFile>,
    sessionArtifacts: List<CodeArtifact>,
): List<ScreenFlowNode> {
    val routeRegex = Regex("""composable\s*\(\s*"([^"]+)"\s*\)""")
    val compRegex = Regex("""@Composable\s+fun\s+([A-Z][A-Za-z0-9_]*Screen[A-Za-z0-9_]*)""")
    val seen = LinkedHashSet<String>()
    val result = mutableListOf<ScreenFlowNode>()

    fun processSource(fileName: String, content: String, artifact: CodeArtifact?) {
        if (!fileName.endsWith(".kt", ignoreCase = true)) return
        if (!seen.add(fileName)) return
        val lower = fileName.lowercase()
        val routes = routeRegex.findAll(content).map { it.groupValues[1] }.distinct().toList()
        val screenFn = compRegex.find(content)?.groupValues?.get(1)
        val isEntry = lower.contains("mainactivity") || lower.contains("splash") || lower.contains("nav")
        val isScreen = lower.contains("screen") || lower.contains("tab") || lower.contains("sheet") || screenFn != null
        val isSettings = lower.contains("setting") || lower.contains("admin") || lower.contains("profile")
        val isComponent = lower.contains("component") || lower.contains("theme")

        if (!isEntry && !isScreen && !isSettings && !isComponent && routes.isEmpty()) return

        val (role, color) = when {
            isEntry -> "ENTRY" to Color(0xFF10B981)
            isSettings -> "SETTINGS" to Color(0xFF0EA5E9)
            isScreen -> "SCREEN" to Color(0xFFD97757)
            else -> "COMPONENT" to Color(0xFFF59E0B)
        }
        val title = screenFn ?: fileName.substringBeforeLast('.')
        result += ScreenFlowNode(
            title = title,
            fileName = fileName,
            roleTag = role,
            accentColor = color,
            lineCount = content.lines().size,
            routes = routes,
            artifact = artifact,
        )
    }

    sessionArtifacts.forEach { art -> processSource(art.fileName, art.code, art) }
    attachedFiles.forEach { file ->
        val art = CodeArtifact(
            fileName = file.fileName,
            language = "kotlin",
            code = file.content,
            targetRepoFullName = file.repoFullName,
            targetBranch = file.branch,
            targetFilePath = file.path,
            targetFileSha = file.sha,
        )
        processSource(file.fileName, file.content, art)
    }

    val order = mapOf("ENTRY" to 0, "SCREEN" to 1, "SETTINGS" to 2, "COMPONENT" to 3)
    return result.sortedBy { order[it.roleTag] ?: 4 }
}
