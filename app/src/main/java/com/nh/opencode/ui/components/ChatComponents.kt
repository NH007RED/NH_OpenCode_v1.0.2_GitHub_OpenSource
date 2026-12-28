package com.nh.opencode.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.OpenInBrowser
import android.net.Uri
import android.content.Intent
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.model.AgentStep
import com.nh.opencode.model.ChatMessage
import com.nh.opencode.model.CodeArtifact
import com.nh.opencode.model.MessageRole
import com.nh.opencode.model.StepStatus
import com.nh.opencode.ui.theme.ClaudePalette
import com.nh.opencode.ui.theme.LocalClaudePalette
import com.nh.opencode.util.CodeParser
import com.nh.opencode.util.MessageSegment
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun ChatMessageItem(
    message: ChatMessage,
    isCommitting: Boolean,
    onOpenArtifact: (CodeArtifact) -> Unit,
    onPushAllArtifacts: (List<CodeArtifact>) -> Unit,
    onRegenerate: (String) -> Unit = {},
    onCopied: () -> Unit,
) {
    val palette = LocalClaudePalette.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var visible by remember(message.id) { mutableStateOf(false) }
    LaunchedEffect(message.id) { visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(
            initialOffsetY = { it / 5 },
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        ),
    ) {
        if (message.role == MessageRole.USER) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.End,
            ) {
                if (message.attachedFiles.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 6.dp),
                    ) {
                        message.attachedFiles.forEach { fileName ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.bgElevated,
                                border = BorderStroke(1.dp, palette.borderSubtle),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = palette.accentTerracotta,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(text = fileName, fontSize = 11.sp, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp),
                    color = palette.bgSurface,
                    modifier = Modifier.widthIn(max = 296.dp),
                ) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                ClaudeStarburstBadge(
                    isSpinning = message.isStreaming,
                    modifier = Modifier.padding(top = 0.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (message.agentSteps.isNotEmpty()) {
                        AgentThinkingCard(
                            messageId = message.id,
                            steps = message.agentSteps,
                            isRunning = message.isStreaming,
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    if (message.isStreaming && message.content.isBlank()) {
                        ShimmerThinkingLines()
                    }

                    if (message.content.isNotBlank()) {
                        // Smooth live streaming with terracotta blinking cursor (AntiGem flow)
                        val cursorTransition = rememberInfiniteTransition(label = "stream_cursor")
                        val cursorAlpha by cursorTransition.animateFloat(
                            initialValue = 0.15f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(460, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse,
                            ),
                            label = "cursorAlpha",
                        )

                        var revealedChars by remember(message.id, message.content) {
                            mutableIntStateOf(if (message.animateReveal) 0 else message.content.length)
                        }
                        LaunchedEffect(message.id, message.content, message.animateReveal) {
                            if (message.animateReveal && revealedChars < message.content.length) {
                                val step = (message.content.length / 36).coerceIn(12, 56)
                                while (revealedChars < message.content.length) {
                                    revealedChars = (revealedChars + step).coerceAtMost(message.content.length)
                                    delay(14L)
                                }
                            } else {
                                revealedChars = message.content.length
                            }
                        }

                        val displayContent = if (revealedChars < message.content.length) {
                            message.content.substring(0, revealedChars)
                        } else {
                            message.content
                        }

                        val (segments, _) = remember(displayContent, message.artifacts) {
                            CodeParser.parseSegments(displayContent)
                        }
                        var artifactIdx = 0
                        segments.forEachIndexed { segIndex, seg ->
                            val isLastSeg = segIndex == segments.lastIndex
                            when (seg) {
                                is MessageSegment.MarkdownText -> {
                                    val showCursor = isLastSeg && (message.isStreaming || revealedChars < message.content.length)
                                    val styled = remember(seg.text, palette, showCursor, cursorAlpha) {
                                        buildAnnotatedString {
                                            append(formatInlineMarkdown(seg.text, palette))
                                            if (showCursor) {
                                                pushStyle(SpanStyle(color = palette.accentTerracotta.copy(alpha = cursorAlpha)))
                                                append(" ▍")
                                                pop()
                                            }
                                        }
                                    }
                                    Text(
                                        text = styled,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(bottom = 10.dp),
                                    )
                                }
                                is MessageSegment.CodeBlock -> {
                                    val resolvedArtifact = message.artifacts.getOrNull(artifactIdx) ?: seg.artifact
                                    artifactIdx++
                                    CodeBlockCard(
                                        language = seg.language,
                                        code = seg.code,
                                        artifact = resolvedArtifact,
                                        onOpenArtifact = onOpenArtifact,
                                        onCopied = onCopied,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                        }
                    }

                    // Multi-File Staged Changes Card + 1-Tap Push All to GitHub
                    if (!message.isStreaming && message.artifacts.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.bgElevated,
                            border = BorderStroke(1.dp, palette.accentTerracotta.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 6.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Staged Changes • ${message.artifacts.size} file(s)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary,
                                )
                                Spacer(Modifier.height(8.dp))
                                message.artifacts.forEach { art ->
                                    val isEdit = !art.originalCode.isNullOrBlank()
                                    val newLines = art.code.lines().size
                                    val oldLines = art.originalCode?.lines()?.size ?: 0
                                    val addedCount = (newLines - oldLines).coerceAtLeast(if (isEdit) 1 else newLines)
                                    val removedCount = (oldLines - newLines).coerceAtLeast(0)
                                    val badgeColor = if (isEdit) Color(0xFFF59E0B) else Color(0xFF10B981)
                                    val badgeLabel = if (isEdit) "EDIT" else "NEW"

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(badgeColor.copy(alpha = 0.08f))
                                            .clickable { onOpenArtifact(art) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = badgeColor.copy(alpha = 0.18f),
                                            ) {
                                                Text(
                                                    text = badgeLabel,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = badgeColor,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(7.dp))
                                            Column {
                                                Text(
                                                    text = art.fileName,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (!art.targetFilePath.isNullOrBlank() && art.targetFilePath != art.fileName) {
                                                    Text(
                                                        text = art.targetFilePath.substringBeforeLast('/', ""),
                                                        fontSize = 10.sp,
                                                        color = palette.textSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "+$addedCount",
                                                fontSize = 10.5.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF10B981),
                                            )
                                            if (removedCount > 0) {
                                                Text(
                                                    text = "-$removedCount",
                                                    fontSize = 10.5.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFEF4444),
                                                )
                                            }
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                text = "Diff",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.accentTerracotta,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                }
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.accentTerracotta,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isCommitting) {
                                            onPushAllArtifacts(message.artifacts)
                                        },
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = if (isCommitting) "Pushing to GitHub..." else "Push All (${message.artifacts.size}) to GitHub",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 1-Tap Antigravity Account Verification Card (fixes New Account Eligibility Error!)
                    val verifyUrl = remember(message.content) {
                        if (message.content.contains("Eligibility check failed", ignoreCase = true) ||
                            message.content.contains("Verify your account", ignoreCase = true) ||
                            message.content.contains("gemini-code-assist/auth", ignoreCase = true)
                        ) {
                            Regex("https://[A-Za-z0-9._~:/?#\\[\\]@!$&'()*+,;=%-]+")
                                .find(message.content.replace("\n", ""))
                                ?.value
                        } else null
                    }
                    if (!message.isStreaming && verifyUrl != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.accentSoft,
                            border = BorderStroke(1.dp, palette.accentTerracotta.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = "New Google Account Verification Required",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                    )
                                }
                                Text(
                                    text = "Step 1: Verify in Chrome -> Step 2: Come back & tap Retry!",
                                    fontSize = 11.5.sp,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(top = 3.dp, bottom = 10.dp),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.accentTerracotta,
                                        modifier = Modifier.weight(1f).clickable {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(verifyUrl)))
                                            }
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Verify in Chrome", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.bgElevated,
                                        border = BorderStroke(1.dp, palette.borderSubtle),
                                        modifier = Modifier.clickable { onRegenerate(message.id) },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.accentTerracotta, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Retry", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Next-Level Colourful Live Streaming Telemetry HUD
                    if (message.isStreaming) {
                        var streamMs by remember(message.id) { mutableLongStateOf(0L) }
                        LaunchedEffect(message.id, message.isStreaming) {
                            val t0 = System.currentTimeMillis()
                            while (true) {
                                streamMs = System.currentTimeMillis() - t0
                                delay(100L)
                            }
                        }
                        val liveSec = String.format(Locale.US, "%.1fs", streamMs / 1000f)
                        val liveTok = (message.content.length / 4).coerceAtLeast(1)
                        val liveTps = ((liveTok * 1000L) / streamMs.coerceAtLeast(500L)).coerceIn(1L, 999L)
                        val pulseInf = rememberInfiniteTransition(label = "live_hud_pulse")
                        val dotAlpha by pulseInf.animateFloat(
                            initialValue = 0.25f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                            label = "hud_dot",
                        )
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(top = 4.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ColourTelemetryPill(text = "LIVE $liveSec", color = Color(0xFF8B5CF6), showPulseDot = true, pulseAlpha = dotAlpha)
                            ColourTelemetryPill(text = "$liveTok tok", color = Color(0xFF10B981))
                            ColourTelemetryPill(text = "$liveTps t/s", color = Color(0xFFF59E0B))
                            if (message.artifacts.isNotEmpty()) {
                                ColourTelemetryPill(text = "${message.artifacts.size} files", color = Color(0xFFEC4899))
                            }
                        }
                    }

                    // AntiGem-style Clean Assistant Action Bar (Copy / Regenerate)
                    if (!message.isStreaming && message.content.isNotBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        clipboard.setText(AnnotatedString(message.content))
                                        onCopied()
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy", fontSize = 11.5.sp, color = palette.textSecondary)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onRegenerate(message.id) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Retry", fontSize = 11.5.sp, color = palette.textSecondary)
                            }
                            if (message.estimatedTokens > 0 || message.durationMs > 0L) {
                                val sec = String.format(Locale.US, "%.1fs", (message.durationMs.coerceAtLeast(100L)) / 1000f)
                                val tok = message.estimatedTokens.coerceAtLeast(1)
                                val tps = ((tok * 1000L) / message.durationMs.coerceAtLeast(500L)).coerceIn(1L, 999L)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ColourTelemetryPill(text = sec, color = Color(0xFF6366F1))
                                    ColourTelemetryPill(text = "$tok tok", color = Color(0xFF059669))
                                    ColourTelemetryPill(text = "$tps t/s", color = Color(0xFFD97706))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShimmerThinkingLines() {
    val palette = LocalClaudePalette.current
    val transition = rememberInfiniteTransition(label = "shimmer_lines")
    val shift by transition.animateFloat(
        initialValue = -200f,
        targetValue = 700f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shift",
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            palette.bgSurface,
            palette.accentTerracotta.copy(alpha = 0.24f),
            palette.bgSurface,
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + 220f, 0f),
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth(0.92f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(brush))
        Box(modifier = Modifier.fillMaxWidth(0.76f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(brush))
        Box(modifier = Modifier.fillMaxWidth(0.54f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(brush))
    }
}

@Composable
fun AgentThinkingCard(
    messageId: String,
    steps: List<AgentStep>,
    isRunning: Boolean,
) {
    val palette = LocalClaudePalette.current
    var expanded by remember(messageId) { mutableStateOf(isRunning) }
    var elapsedMs by remember(messageId) { mutableLongStateOf(0L) }
    var wasRunning by remember(messageId) { mutableStateOf(isRunning) }

    // Live elapsed thinking timer + smooth auto-collapse on finish (AntiGem flow)
    LaunchedEffect(messageId, isRunning) {
        if (isRunning) {
            wasRunning = true
            expanded = true
            val start = System.currentTimeMillis() - elapsedMs
            while (true) {
                elapsedMs = System.currentTimeMillis() - start
                delay(100L)
            }
        } else if (wasRunning) {
            wasRunning = false
            delay(450L)
            expanded = false
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "agent_card")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(640, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val shimmerX by pulseTransition.animateFloat(
        initialValue = -160f,
        targetValue = 680f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerX",
    )

    val secText = String.format(Locale.US, "%.1fs", elapsedMs / 1000f)
    val activeStepLabel = steps.lastOrNull()?.label.orEmpty()
    val (stageTag, stageColor) = remember(activeStepLabel, isRunning) {
        classifyStepBadge(activeStepLabel)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.bgElevated,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (isRunning) stageColor.copy(alpha = 0.55f) else palette.borderSubtle,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            if (isRunning) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFEC4899),
                                    Color(0xFF8B5CF6),
                                    Color(0xFF0EA5E9),
                                    Color(0xFF10B981),
                                    Color(0xFFF59E0B),
                                ),
                                start = Offset(shimmerX, 0f),
                                end = Offset(shimmerX + 340f, 0f),
                            )
                        )
                )
            }
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isRunning) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .alpha(pulseAlpha)
                                    .clip(CircleShape)
                                    .background(stageColor)
                            )
                            Spacer(Modifier.width(7.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = stageColor.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = stageTag,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = stageColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Spacer(Modifier.width(7.dp))
                        }
                        Text(
                            text = if (isRunning) {
                                "$secText • ${steps.size} steps"
                            } else if (elapsedMs > 0L) {
                                "Completed in $secText • ${steps.size} steps"
                            } else {
                                "Agent completed • ${steps.size} steps"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isRunning) stageColor else palette.textSecondary,
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn(tween(200)) + expandVertically(),
                    exit = fadeOut(tween(180)) + shrinkVertically(),
                ) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        steps.forEach { step ->
                            val cleanStep = step.label
                                .replace(Regex("\\[([^\\]]+)\\]\\(file://\\S+\\)"), "$1")
                                .trim()
                            val toolIcon = pickToolIcon(cleanStep)
                            val (stepTag, stepColor) = classifyStepBadge(cleanStep)
                            val rowBg = if (step.status == StepStatus.ACTIVE) {
                                stepColor.copy(alpha = 0.13f)
                            } else {
                                stepColor.copy(alpha = 0.06f)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(rowBg)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                when (step.status) {
                                    StepStatus.DONE -> {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                    StepStatus.ACTIVE -> {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .alpha(pulseAlpha)
                                                .clip(CircleShape)
                                                .background(stepColor)
                                        )
                                    }
                                    StepStatus.ERROR -> {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = stepColor.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = stepTag,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = stepColor,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = toolIcon,
                                    contentDescription = null,
                                    tint = stepColor,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = cleanStep,
                                    fontSize = 11.8.sp,
                                    color = palette.textPrimary,
                                    maxLines = 2,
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

private fun pickToolIcon(label: String): ImageVector {
    val l = label.lowercase()
    return when {
        l.contains("search") || l.contains("scan") -> Icons.Rounded.Search
        l.contains("run") || l.contains("cli") || l.contains("agy") -> Icons.Rounded.Terminal
        l.contains("edit") || l.contains("writ") || l.contains("updat") -> Icons.Rounded.Build
        l.contains("read") || l.contains("attach") || l.contains("open") -> Icons.Rounded.Description
        else -> Icons.Rounded.AutoAwesome
    }
}

@Composable
fun CodeBlockCard(
    language: String,
    code: String,
    artifact: CodeArtifact,
    onOpenArtifact: (CodeArtifact) -> Unit,
    onCopied: () -> Unit,
) {
    val palette = LocalClaudePalette.current
    val clipboard = LocalClipboardManager.current
    val highlighted = remember(code, palette) { SyntaxHighlighter.highlight(code, palette) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.bgCodeBlock,
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgSurface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = language.lowercase(),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.textSecondary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            clipboard.setText(AnnotatedString(code))
                            onCopied()
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(text = "Copy", fontSize = 12.sp, color = palette.textSecondary)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = highlighted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = palette.textPrimary,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.bgSurface,
                    border = BorderStroke(1.dp, palette.borderSubtle),
                    modifier = Modifier.clickable { onOpenArtifact(artifact) },
                ) {
                    Text(
                        text = "Open Artifact",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

private val mdHeadingRegex = Regex("^#{1,3}\\s+", RegexOption.MULTILINE)
private val mdInlineRegex = Regex("(\\*\\*[^*]+\\*\\*)|(`[^`]+`)")

private fun formatInlineMarkdown(raw: String, palette: ClaudePalette): AnnotatedString {
    return buildAnnotatedString {
        val cleaned = raw.replace(mdHeadingRegex, "").replace(Regex("\\[([^\\]]+)\\]\\(file://\\S+\\)"), "`$1`")
        var last = 0
        for (m in mdInlineRegex.findAll(cleaned)) {
            if (m.range.first > last) {
                append(cleaned.substring(last, m.range.first))
            }
            val token = m.value
            if (token.startsWith("**") && token.endsWith("**") && token.length > 4) {
                pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = palette.textPrimary))
                append(token.substring(2, token.length - 2))
                pop()
            } else if (token.startsWith("`") && token.endsWith("`") && token.length > 2) {
                pushStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = palette.bgSurface,
                        color = palette.accentTerracotta,
                    )
                )
                append(token.substring(1, token.length - 1))
                pop()
            } else {
                append(token)
            }
            last = m.range.last + 1
        }
        if (last < cleaned.length) {
            append(cleaned.substring(last))
        }
    }
}


@Composable
private fun ColourTelemetryPill(
    text: String,
    color: Color,
    showPulseDot: Boolean = false,
    pulseAlpha: Float = 1f,
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = color.copy(alpha = 0.13f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showPulseDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
            )
        }
    }
}

private fun classifyStepBadge(label: String): Pair<String, Color> {
    val l = label.lowercase()
    return when {
        l.contains("error") || l.contains("fail") -> "FIX" to Color(0xFFEF4444)
        l.contains("creat") || l.contains("new file") || l.contains("generat") || l.contains("writ") -> "CREATE" to Color(0xFF10B981)
        l.contains("edit") || l.contains("patch") || l.contains("updat") || l.contains("modif") -> "EDIT" to Color(0xFFF59E0B)
        l.contains("build") || l.contains("apk") || l.contains("push") || l.contains("github") || l.contains("gradle") -> "BUILD" to Color(0xFF0EA5E9)
        l.contains("read") || l.contains("scan") || l.contains("search") || l.contains("attach") -> "SCAN" to Color(0xFF6366F1)
        else -> "THINK" to Color(0xFF8B5CF6)
    }
}
