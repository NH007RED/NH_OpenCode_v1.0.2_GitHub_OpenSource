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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.model.CodeArtifact
import com.nh.opencode.ui.components.WarmCapsuleIconButton
import com.nh.opencode.ui.components.WarmHeaderCapsule
import com.nh.opencode.ui.components.WarmMenuCircleButton
import com.nh.opencode.ui.theme.LocalClaudePalette

@Composable
fun ArtifactsTabView(
    artifacts: List<CodeArtifact>,
    onOpenDrawer: () -> Unit,
    onOpenBuiltApks: () -> Unit,
    onExportZip: () -> Unit,
    onOpenArtifact: (CodeArtifact) -> Unit,
    onCopyArtifact: (CodeArtifact) -> Unit,
    onGeneratePrompt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalClaudePalette.current
    var promptDraft by remember { mutableStateOf("") }
    var livePreviewArt by remember { mutableStateOf<CodeArtifact?>(null) }
    val solidPillBg = if (palette.isDark) Color(0xFFF3F2EC) else Color(0xFF141413)
    val solidPillContent = if (palette.isDark) Color(0xFF141413) else Color.White

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgPrimary)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar matching screenshot 1232477.jpg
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
                        icon = Icons.Outlined.Android,
                        contentDescription = "My Built APKs",
                        onClick = onOpenBuiltApks,
                    )
                    WarmCapsuleIconButton(
                        icon = Icons.Outlined.FolderZip,
                        contentDescription = "Export Project ZIP",
                        onClick = onExportZip,
                    )
                }
            }

            Text(
                text = "Artifacts",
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
                if (artifacts.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.bgSurface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Code,
                                contentDescription = null,
                                tint = palette.accentTerracotta,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "No artifacts generated yet",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "Ask NH OpenCode below to build a Kotlin screen, HTML5 tool, or component — every generated file appears here.",
                            fontSize = 13.sp,
                            color = palette.textSecondary,
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(artifacts, key = { it.id }) { art ->
                            Surface(
                                onClick = { onOpenArtifact(art) },
                                shape = RoundedCornerShape(18.dp),
                                color = palette.bgSurface,
                                border = BorderStroke(0.7.dp, palette.borderSubtle),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.bgElevated,
                                        modifier = Modifier.size(42.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Code,
                                                contentDescription = null,
                                                tint = palette.accentTerracotta,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = art.fileName,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${art.language.uppercase()} · Tap to inspect & commit",
                                            fontSize = 12.sp,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    val isWebPreviewable = art.language.equals("html", ignoreCase = true) ||
                                        art.language.equals("svg", ignoreCase = true) ||
                                        art.fileName.endsWith(".html", ignoreCase = true)
                                    if (isWebPreviewable) {
                                        Surface(
                                            onClick = { livePreviewArt = art },
                                            shape = RoundedCornerShape(10.dp),
                                            color = palette.accentTerracotta,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(2.dp))
                                                Text("Live", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = palette.textSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable { onCopyArtifact(art) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating bottom prompt pill matching screenshot 1232477.jpg
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.bgElevated,
            border = BorderStroke(0.8.dp, palette.borderSubtle),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (promptDraft.isEmpty()) {
                        Text(
                            text = "Make a doc, HTML app, or tool...",
                            fontSize = 14.5.sp,
                            color = palette.textSecondary,
                        )
                    }
                    BasicTextField(
                        value = promptDraft,
                        onValueChange = { promptDraft = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.5.sp),
                        cursorBrush = SolidColor(palette.accentTerracotta),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (promptDraft.isNotBlank()) solidPillBg else palette.bgSurface)
                        .clickable(enabled = promptDraft.isNotBlank()) {
                            val p = promptDraft.trim()
                            promptDraft = ""
                            onGeneratePrompt(p)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Generate",
                        tint = if (promptDraft.isNotBlank()) solidPillContent else palette.textSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        livePreviewArt?.let { previewTarget ->
            HtmlLivePreviewDialog(
                artifact = previewTarget,
                onDismiss = { livePreviewArt = null },
            )
        }
    }
}
