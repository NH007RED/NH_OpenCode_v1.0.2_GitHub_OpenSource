package com.nh.opencode.ui.screens

import android.content.Intent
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.model.CodeArtifact
import com.nh.opencode.ui.components.SyntaxHighlighter
import com.nh.opencode.ui.theme.LocalClaudePalette
import com.nh.opencode.util.CodeParser
import com.nh.opencode.util.DiffType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtifactBottomSheet(
    artifact: CodeArtifact,
    defaultBranch: String,
    isCommitting: Boolean,
    onDismiss: () -> Unit,
    onCopied: () -> Unit,
    onCommit: (filePath: String, branch: String, commitMessage: String) -> Unit,
) {
    val palette = LocalClaudePalette.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by remember { mutableIntStateOf(if (artifact.originalCode != null) 1 else 0) }
    var showCommitDialog by remember { mutableStateOf(false) }

    val diffLines = remember(artifact.originalCode, artifact.code) {
        CodeParser.computeSimpleDiff(artifact.originalCode, artifact.code)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgElevated,
        scrimColor = Color.Black.copy(alpha = 0.45f),
    ) {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.88f)) {
            Text(
                text = artifact.fileName,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 14.dp),
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Code", "Diff").forEachIndexed { idx, title ->
                    val active = selectedTab == idx
                    Column(
                        modifier = Modifier.weight(1f).clickable { selectedTab = idx },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) palette.textPrimary else palette.textSecondary,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                        Box(
                            modifier = Modifier.fillMaxWidth().height(2.dp)
                                .background(if (active) palette.textPrimary else palette.borderSubtle)
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth().background(palette.bgPrimary)) {
                if (selectedTab == 0) {
                    val codeLines = remember(artifact.code) { artifact.code.lines() }
                    LazyColumn(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                        items(codeLines.indices.toList()) { idx ->
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${idx + 1}".padStart(3, ' '),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = palette.textSecondary,
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = SyntaxHighlighter.highlight(codeLines[idx], palette),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    color = palette.textPrimary,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                        items(diffLines) { dl ->
                            val bg = when (dl.type) {
                                DiffType.ADDED -> palette.diffAddedBg
                                DiffType.REMOVED -> palette.diffRemovedBg
                                DiffType.UNCHANGED -> Color.Transparent
                            }
                            val prefix = when (dl.type) {
                                DiffType.ADDED -> "+"
                                DiffType.REMOVED -> "-"
                                DiffType.UNCHANGED -> " "
                            }
                            val prefixColor = when (dl.type) {
                                DiffType.ADDED -> palette.diffAddedText
                                DiffType.REMOVED -> palette.diffRemovedText
                                DiffType.UNCHANGED -> palette.textSecondary
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().background(bg)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = prefix,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = prefixColor,
                                    modifier = Modifier.width(16.dp),
                                )
                                Text(
                                    text = SyntaxHighlighter.highlight(dl.text, palette),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    color = palette.textPrimary,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.borderSubtle)

            Row(
                modifier = Modifier.fillMaxWidth().background(palette.bgElevated)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.bgSurface,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.clickable {
                        clipboard.setText(AnnotatedString(artifact.code))
                        onCopied()
                    },
                ) {
                    Text(
                        text = "Copy",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.bgSurface,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.clickable {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, artifact.fileName)
                            putExtra(Intent.EXTRA_TEXT, artifact.code)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Export ${artifact.fileName}"))
                    },
                ) {
                    Text(
                        text = "Export",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    )
                }

                Button(
                    onClick = { showCommitDialog = true },
                    enabled = !isCommitting,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta, contentColor = Color.White),
                    modifier = Modifier.weight(1f),
                ) {
                    if (isCommitting) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text(text = "Commit to GitHub", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showCommitDialog) {
        var filePath by remember { mutableStateOf(artifact.targetFilePath ?: artifact.fileName) }
        var branch by remember { mutableStateOf(artifact.targetBranch ?: defaultBranch) }
        var commitMsg by remember { mutableStateOf("Update ${artifact.fileName} via NH OpenCode") }

        AlertDialog(
            onDismissRequest = { showCommitDialog = false },
            containerColor = palette.bgElevated,
            title = { Text("Commit to GitHub", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = filePath, onValueChange = { filePath = it }, label = { Text("Repository File Path") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("Target Branch") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = commitMsg, onValueChange = { commitMsg = it }, label = { Text("Commit Message") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCommitDialog = false
                        onCommit(filePath, branch, commitMsg)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentTerracotta),
                ) { Text("Push Commit", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showCommitDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            },
        )
    }
}
