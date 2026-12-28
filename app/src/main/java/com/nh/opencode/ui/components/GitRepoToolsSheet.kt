package com.nh.opencode.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.nh.opencode.data.GitHubClient
import com.nh.opencode.model.GitHubRepo
import com.nh.opencode.ui.theme.LocalClaudePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class DiagramLayer(val label: String, val colorHex: Long) {
    ENTRY("Entry & Navigation", 0xFF0F766E),
    UI("UI Screens & Components", 0xFFD97757),
    LOGIC("ViewModels & Core Logic", 0xFF4F46E5),
    DATA("Data, API & Models", 0xFF059669),
    BUILD("Gradle, Config & CI", 0xFFB45309),
}

private data class RepoDiagramNode(
    val path: String,
    val fileName: String,
    val lineCount: Int,
    val layer: DiagramLayer,
    val linkedTargets: List<String>,
)

private enum class IngestFilter(val label: String) {
    ALL("All Code"),
    KOTLIN("Kotlin / Java"),
    UI("UI & XML"),
    CONFIG("Gradle & CI"),
}

private suspend fun loadRepoSourceMap(
    repo: GitHubRepo,
    githubToken: String,
    localWorkspaceRoot: String,
    forceRemote: Boolean = false,
): Result<LinkedHashMap<String, String>> = withContext(Dispatchers.IO) {
    val localCandidate = File(File(localWorkspaceRoot), repo.name)
    if (!forceRemote && localCandidate.exists() && localCandidate.isDirectory) {
        val localFiles = scanLocalRepoTextFiles(localCandidate)
        if (localFiles.isNotEmpty()) {
            return@withContext Result.success(localFiles)
        }
    }
    if (githubToken.isBlank()) {
        return@withContext Result.failure(
            IllegalStateException("GitHub token connected nahi hai aur local folder empty hai.")
        )
    }
    GitHubClient().downloadRepoTextFiles(
        token = githubToken,
        repoFullName = repo.fullName,
        branch = repo.defaultBranch,
    )
}

private fun scanLocalRepoTextFiles(rootDir: File, maxFiles: Int = 90): LinkedHashMap<String, String> {
    val skippedDirs = setOf(".git", "build", ".gradle", "node_modules", ".idea", "dist", "out")
    val binaryExts = setOf(
        "png", "jpg", "jpeg", "webp", "gif", "ico", "bmp",
        "jks", "keystore", "jar", "aar", "so", "apk", "aab",
        "zip", "gz", "tar", "pdf", "mp3", "mp4", "wav", "ogg",
        "ttf", "otf", "woff", "woff2", "class", "dex", "bin",
    )
    val collected = mutableListOf<Pair<String, String>>()
    fun walk(dir: File) {
        if (collected.size >= maxFiles) return
        val children = dir.listFiles()?.sortedBy { it.name.lowercase() } ?: return
        for (child in children) {
            if (collected.size >= maxFiles) return
            if (child.isDirectory) {
                if (child.name !in skippedDirs) walk(child)
            } else if (child.isFile && child.length() in 1L..140_000L) {
                val ext = child.extension.lowercase()
                if (ext in binaryExts) continue
                val rel = child.relativeTo(rootDir).path.replace('\\', '/')
                val text = runCatching { child.readText(Charsets.UTF_8) }.getOrNull() ?: continue
                if (text.contains('\u0000')) continue
                collected.add(rel to text)
            }
        }
    }
    walk(rootDir)
    val sorted = LinkedHashMap<String, String>()
    collected.sortedBy { it.first }.forEach { (k, v) -> sorted[k] = v }
    return sorted
}

private fun classifyLayer(path: String): DiagramLayer {
    val lower = path.lowercase()
    val name = path.substringAfterLast('/').lowercase()
    return when {
        name.contains("mainactivity") || name.contains("application") || name.contains("nav") ||
            name == "index.html" || name == "main.kt" || name == "app.kt" -> DiagramLayer.ENTRY
        lower.endsWith(".gradle") || lower.endsWith(".gradle.kts") || lower.endsWith(".yml") ||
            lower.endsWith(".yaml") || lower.endsWith(".properties") || lower.endsWith(".pro") ||
            name == "androidmanifest.xml" || lower.endsWith(".json") || lower.endsWith(".toml") -> DiagramLayer.BUILD
        lower.contains("/ui/") || name.contains("screen") || name.contains("view") && !name.contains("viewmodel") ||
            name.contains("sheet") || name.contains("dialog") || name.contains("theme") ||
            name.contains("component") || lower.endsWith(".xml") || lower.endsWith(".css") -> DiagramLayer.UI
        lower.contains("/viewmodel/") || name.contains("viewmodel") || lower.contains("/runtime/") ||
            lower.contains("/core/") || lower.contains("/service/") || name.contains("engine") ||
            name.contains("manager") -> DiagramLayer.LOGIC
        else -> DiagramLayer.DATA
    }
}

private fun buildArchitectureNodes(files: Map<String, String>): List<RepoDiagramNode> {
    val nameToPath = HashMap<String, String>()
    files.keys.forEach { path ->
        val base = path.substringAfterLast('/').substringBeforeLast('.')
        if (base.length >= 3) nameToPath[base] = path
    }
    return files.entries.map { (path, content) ->
        val fileName = path.substringAfterLast('/')
        val ownBase = fileName.substringBeforeLast('.')
        val links = LinkedHashSet<String>()
        content.lineSequence().take(80).forEach { line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("import ")) {
                val symbol = trimmed.removePrefix("import ").trim().substringAfterLast('.').removeSuffix(";")
                val target = nameToPath[symbol]
                if (target != null && target != path) links.add(target)
            }
        }
        if (links.size < 4) {
            for ((base, target) in nameToPath) {
                if (target != path && base != ownBase && base.length >= 6 && content.contains(base)) {
                    links.add(target)
                    if (links.size >= 4) break
                }
            }
        }
        RepoDiagramNode(
            path = path,
            fileName = fileName,
            lineCount = content.count { it == '\n' } + 1,
            layer = classifyLayer(path),
            linkedTargets = links.toList(),
        )
    }
}

private fun buildAsciiTree(paths: List<String>): String {
    if (paths.isEmpty()) return "(empty)"
    val sb = StringBuilder()
    val sorted = paths.sorted()
    val seenDirs = HashSet<String>()
    for (p in sorted) {
        val parts = p.split('/')
        var prefix = ""
        for (i in 0 until parts.lastIndex) {
            prefix = if (prefix.isEmpty()) parts[i] else "$prefix/${parts[i]}"
            if (seenDirs.add(prefix)) {
                val indent = "│   ".repeat(i)
                sb.append(indent).append("├── ").append(parts[i]).append("/\n")
            }
        }
        val indent = "│   ".repeat(parts.lastIndex)
        sb.append(indent).append("└── ").append(parts.last()).append("\n")
    }
    return sb.toString().trimEnd()
}

private fun formatTokenEstimate(charCount: Int): String {
    val tokens = (charCount / 4).coerceAtLeast(1)
    return if (tokens >= 1000) {
        val k = tokens / 1000.0
        String.format("%.1fk", k)
    } else {
        "$tokens"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoDiagramSheet(
    repo: GitHubRepo,
    githubToken: String,
    localWorkspaceRoot: String,
    onDismiss: () -> Unit,
    onAskAiAboutFile: (String, String) -> Unit,
) {
    val palette = LocalClaudePalette.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var filesMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var nodes by remember { mutableStateOf<List<RepoDiagramNode>>(emptyList()) }
    var selectedNode by remember { mutableStateOf<RepoDiagramNode?>(null) }
    var inspectingPath by remember { mutableStateOf<String?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    fun load(forceRemote: Boolean) {
        scope.launch {
            isLoading = true
            errorMsg = null
            val res = loadRepoSourceMap(repo, githubToken, localWorkspaceRoot, forceRemote)
            res.onSuccess { map ->
                filesMap = map
                nodes = buildArchitectureNodes(map)
                selectedNode = nodes.firstOrNull()
                isLoading = false
            }.onFailure { err ->
                errorMsg = err.message ?: "Failed to load repository architecture."
                isLoading = false
            }
        }
    }

    LaunchedEffect(repo.fullName) { load(forceRemote = false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgElevated,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF4F46E5).copy(alpha = 0.14f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountTree,
                        contentDescription = null,
                        tint = Color(0xFF4F46E5),
                        modifier = Modifier.padding(8.dp).size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GitDiagram · ${repo.name}",
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${nodes.size} modules · Tap any box to inspect code",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                    )
                }
                IconButton(onClick = { load(forceRemote = true) }) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Reload from GitHub", tint = palette.textSecondary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.textSecondary)
                }
            }

            Spacer(Modifier.height(10.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = palette.accentTerracotta)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Scanning ${repo.fullName} architecture...",
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
                errorMsg != null -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFDC2626).copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = errorMsg.orEmpty(),
                                fontSize = 13.sp,
                                color = Color(0xFFB91C1C),
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { load(forceRemote = true) }) {
                                Text("Retry from GitHub")
                            }
                        }
                    }
                }
                else -> {
                    val grouped = remember(nodes) {
                        DiagramLayer.entries.mapNotNull { layer ->
                            val list = nodes.filter { it.layer == layer }
                            if (list.isEmpty()) null else layer to list
                        }
                    }

                    // Interactive Flow Mini-Graph Canvas (Pinch/Pan Zoom)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.bgSurface,
                        border = BorderStroke(0.8.dp, palette.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    zoomScale = (zoomScale * zoom).coerceIn(0.75f, 2.2f)
                                    panOffset = Offset(
                                        (panOffset.x + pan.x).coerceIn(-220f, 220f),
                                        (panOffset.y + pan.y).coerceIn(-120f, 120f),
                                    )
                                }
                            },
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = zoomScale,
                                        scaleY = zoomScale,
                                        translationX = panOffset.x,
                                        translationY = panOffset.y,
                                    ),
                            ) {
                                val layerCenters = grouped.mapIndexed { idx, (layer, list) ->
                                    val x = if (grouped.size == 1) size.width * 0.5f
                                    else size.width * (0.12f + 0.76f * idx / (grouped.size - 1))
                                    Triple(layer, Offset(x, size.height * 0.52f), list.size)
                                }
                                // Connecting architecture arrows between layers
                                for (i in 0 until layerCenters.lastIndex) {
                                    val p1 = layerCenters[i].second
                                    val p2 = layerCenters[i + 1].second
                                    val midX = (p1.x + p2.x) * 0.5f
                                    val path = Path().apply {
                                        moveTo(p1.x + 28f, p1.y)
                                        cubicTo(midX, p1.y - 34f, midX, p2.y + 34f, p2.x - 28f, p2.y)
                                    }
                                    drawPath(
                                        path = path,
                                        color = Color(layerCenters[i].first.colorHex).copy(alpha = 0.55f),
                                        style = Stroke(width = 4f),
                                    )
                                }
                                // Layer Hub Circles
                                layerCenters.forEach { (layer, center, count) ->
                                    val c = Color(layer.colorHex)
                                    drawCircle(color = c.copy(alpha = 0.16f), radius = 38f, center = center)
                                    drawCircle(
                                        color = c,
                                        radius = 24f + (count.coerceAtMost(12) * 0.8f),
                                        center = center,
                                        style = Stroke(width = 4f),
                                    )
                                    drawCircle(color = c, radius = 10f, center = center)
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.bgElevated.copy(alpha = 0.9f),
                                ) {
                                    Text(
                                        text = "Pinch/Drag Architecture Map · ${grouped.size} Layers",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            if (zoomScale != 1f || panOffset != Offset.Zero) {
                                TextButton(
                                    onClick = { zoomScale = 1f; panOffset = Offset.Zero },
                                    modifier = Modifier.align(Alignment.TopEnd),
                                ) {
                                    Text("Reset", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Interactive Layer Boxes (GitDiagram style)
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 18.dp),
                    ) {
                        items(grouped) { (layer, layerNodes) ->
                            val accent = Color(layer.colorHex)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = accent.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(accent),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${layer.label} (${layerNodes.size})",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(layerNodes, key = { it.path }) { node ->
                                            val active = selectedNode?.path == node.path
                                            Surface(
                                                onClick = {
                                                    selectedNode = node
                                                    inspectingPath = node.path
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (active) accent.copy(alpha = 0.16f) else palette.bgElevated,
                                                border = BorderStroke(
                                                    width = if (active) 1.4.dp else 0.8.dp,
                                                    color = if (active) accent else palette.borderSubtle,
                                                ),
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .width(168.dp)
                                                        .padding(10.dp),
                                                ) {
                                                    Text(
                                                        text = node.fileName,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = "${node.lineCount} lines · ${node.linkedTargets.size} links",
                                                        fontSize = 10.5.sp,
                                                        color = palette.textSecondary,
                                                    )
                                                    if (node.linkedTargets.isNotEmpty()) {
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = "→ ${node.linkedTargets.take(2).joinToString(", ") { it.substringAfterLast('/') }}",
                                                            fontSize = 10.sp,
                                                            color = accent,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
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
                }
            }
        }
    }

    // Inline Source File Viewer when a Diagram Box is clicked
    val activeFile = inspectingPath
    if (activeFile != null) {
        val codeText = filesMap[activeFile].orEmpty()
        AlertDialog(
            onDismissRequest = { inspectingPath = null },
            containerColor = palette.bgElevated,
            title = {
                Column {
                    Text(
                        text = activeFile.substringAfterLast('/'),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = activeFile,
                        fontSize = 11.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgSurface)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp),
                ) {
                    Text(
                        text = codeText.take(24_000),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = palette.textPrimary,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        inspectingPath = null
                        onDismiss()
                        onAskAiAboutFile(activeFile, codeText)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                ) {
                    Text("Ask AI", fontSize = 12.5.sp)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString(codeText))
                    }) {
                        Text("Copy")
                    }
                    TextButton(onClick = { inspectingPath = null }) {
                        Text("Close")
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoIngestSheet(
    repo: GitHubRepo,
    githubToken: String,
    localWorkspaceRoot: String,
    onDismiss: () -> Unit,
    onSendDigestToChat: (String) -> Unit,
    onShowToast: (String) -> Unit,
) {
    val palette = LocalClaudePalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var filesMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var activeFilter by remember { mutableStateOf(IngestFilter.ALL) }

    fun load(forceRemote: Boolean) {
        scope.launch {
            isLoading = true
            errorMsg = null
            val res = loadRepoSourceMap(repo, githubToken, localWorkspaceRoot, forceRemote)
            res.onSuccess { map ->
                filesMap = map
                isLoading = false
            }.onFailure { err ->
                errorMsg = err.message ?: "Failed to digest repository."
                isLoading = false
            }
        }
    }

    LaunchedEffect(repo.fullName) { load(forceRemote = false) }

    val filteredFiles = remember(filesMap, activeFilter) {
        when (activeFilter) {
            IngestFilter.ALL -> filesMap
            IngestFilter.KOTLIN -> filesMap.filterKeys { it.endsWith(".kt", true) || it.endsWith(".java", true) }
            IngestFilter.UI -> filesMap.filterKeys {
                it.contains("/ui/", true) || it.endsWith(".xml", true) || it.endsWith(".html", true) || it.endsWith(".css", true)
            }
            IngestFilter.CONFIG -> filesMap.filterKeys {
                it.endsWith(".gradle", true) || it.endsWith(".gradle.kts", true) ||
                    it.endsWith(".yml", true) || it.endsWith(".yaml", true) ||
                    it.endsWith(".json", true) || it.endsWith(".properties", true)
            }
        }
    }

    val fullDigest = remember(filteredFiles, repo.fullName) {
        if (filteredFiles.isEmpty()) ""
        else buildString {
            appendLine("Repository: ${repo.fullName} (branch: ${repo.defaultBranch})")
            appendLine("Files analyzed: ${filteredFiles.size}")
            appendLine()
            appendLine("Directory structure:")
            appendLine(buildAsciiTree(filteredFiles.keys.toList()))
            appendLine()
            filteredFiles.forEach { (path, content) ->
                appendLine("================================================")
                appendLine("FILE: $path")
                appendLine("================================================")
                appendLine(content)
                appendLine()
            }
        }
    }

    val totalLines = remember(filteredFiles) {
        filteredFiles.values.sumOf { text -> text.count { it == '\n' } + 1 }
    }
    val estTokens = remember(fullDigest) { formatTokenEstimate(fullDigest.length) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgElevated,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accentTerracotta.copy(alpha = 0.14f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = palette.accentTerracotta,
                        modifier = Modifier.padding(8.dp).size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GitIngest · ${repo.name}",
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Full repo AI-ready single-page digest",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                    )
                }
                IconButton(onClick = { load(forceRemote = true) }) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Reload", tint = palette.textSecondary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.textSecondary)
                }
            }

            Spacer(Modifier.height(10.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = palette.accentTerracotta)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Compiling ${repo.name} into AI Digest...",
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
                errorMsg != null -> {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = Color(0xFFB91C1C),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp),
                    )
                }
                else -> {
                    // Summary Metrics Strip (GitIngest style)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DigestStatBox("Files", "${filteredFiles.size}", Modifier.weight(1f))
                        DigestStatBox("Lines", "$totalLines", Modifier.weight(1f))
                        DigestStatBox("Est. Tokens", estTokens, Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(8.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(IngestFilter.entries) { f ->
                            FilterChip(
                                selected = activeFilter == f,
                                onClick = { activeFilter = f },
                                label = { Text(f.label, fontSize = 12.sp) },
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Digest Preview Box
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.bgSurface,
                        border = BorderStroke(0.8.dp, palette.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp),
                        ) {
                            Text(
                                text = fullDigest.take(32_000) + if (fullDigest.length > 32_000) "\n\n... [Full ${fullDigest.length} chars included in Copy All / Export .txt]" else "",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = palette.textPrimary,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Action Buttons Row: Send to Chat, Copy All, Export .txt
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                val chatSafeDigest = if (fullDigest.length > 26_000) {
                                    "Analyze this full repository (${repo.fullName}, ${filteredFiles.size} files, ~$estTokens tokens):\n\n" +
                                        fullDigest.take(26_000) + "\n... [truncated for prompt safety]"
                                } else {
                                    "Analyze this full repository (${repo.fullName}, ${filteredFiles.size} files, ~$estTokens tokens):\n\n$fullDigest"
                                }
                                onDismiss()
                                onSendDigestToChat(chatSafeDigest)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f),
                        ) {
                            Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Send to AI", fontSize = 12.5.sp, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(fullDigest))
                                onShowToast("Copied full repo digest (~$estTokens tokens)!")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy All", fontSize = 12.5.sp, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val outFile = File(context.cacheDir, "${repo.name}_GitIngest.txt")
                                    outFile.writeText(fullDigest, Charsets.UTF_8)
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        outFile,
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_SUBJECT, "${repo.name} AI Repo Digest")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Export ${repo.name}_GitIngest.txt"))
                                }.onFailure { err ->
                                    onShowToast("Export failed: ${err.message}")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.9f),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(".txt", fontSize = 12.5.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DigestStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalClaudePalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.bgSurface,
        border = BorderStroke(0.7.dp, palette.borderSubtle),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Text(text = label, fontSize = 10.5.sp, color = palette.textSecondary)
        }
    }
}

@Composable
fun DeleteRepoConfirmDialog(
    repo: GitHubRepo,
    githubToken: String,
    localWorkspaceRoot: String,
    onDismiss: () -> Unit,
    onDeleted: (String) -> Unit,
) {
    val palette = LocalClaudePalette.current
    val scope = rememberCoroutineScope()
    var confirmInput by remember { mutableStateOf("") }
    var deleteLocalToo by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val localFolder = remember(localWorkspaceRoot, repo.name) {
        File(File(localWorkspaceRoot), repo.name)
    }
    val hasLocalFolder = remember(localFolder) { localFolder.exists() && localFolder.isDirectory }
    val canConfirm = confirmInput.trim() == repo.name && !isDeleting

    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        containerColor = palette.bgElevated,
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = Color(0xFFDC2626),
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = "Delete Repository?",
                fontWeight = FontWeight.Bold,
                color = Color(0xFFDC2626),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Yeh action permanent hai! GitHub se \"${repo.fullName}\" aur uske saare commits, branches aur releases permanently delete ho jayenge.",
                    fontSize = 12.5.sp,
                    color = palette.textPrimary,
                )
                Text(
                    text = "Confirm karne ke liye neeche exact repo name type karein: ${repo.name}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary,
                )
                OutlinedTextField(
                    value = confirmInput,
                    onValueChange = { confirmInput = it; errorText = null },
                    placeholder = { Text(repo.name, fontSize = 13.sp) },
                    singleLine = true,
                    enabled = !isDeleting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (hasLocalFolder) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isDeleting) { deleteLocalToo = !deleteLocalToo },
                    ) {
                        Checkbox(
                            checked = deleteLocalToo,
                            onCheckedChange = { deleteLocalToo = it },
                            enabled = !isDeleting,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Also delete local folder (${localFolder.name})",
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                        )
                    }
                }
                if (errorText != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFDC2626).copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorText.orEmpty(),
                            fontSize = 11.5.sp,
                            color = Color(0xFFB91C1C),
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFDC2626),
                    contentColor = Color.White,
                ),
                onClick = {
                    scope.launch {
                        isDeleting = true
                        errorText = null
                        val res = GitHubClient().deleteRepository(githubToken, repo.fullName)
                        res.onSuccess {
                            if (deleteLocalToo && localFolder.exists()) {
                                withContext(Dispatchers.IO) { runCatching { localFolder.deleteRecursively() } }
                            }
                            isDeleting = false
                            onDeleted("Deleted ${repo.fullName}")
                        }.onFailure { err ->
                            isDeleting = false
                            errorText = err.message ?: "Delete failed."
                        }
                    }
                },
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Deleting...")
                } else {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete")
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isDeleting, onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
