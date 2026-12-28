package com.nh.opencode.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.opencode.ui.theme.LocalClaudePalette
import kotlin.math.roundToInt

@Composable
fun FloatingTerminalOverlay(
    logs: List<String>,
    editedFiles: List<String>,
    isRunning: Boolean,
    isMinimized: Boolean,
    onToggleMinimize: () -> Unit,
    onClearLogs: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalClaudePalette.current
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val pulse = rememberInfiniteTransition(label = "term_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "termDot",
    )

    val termBg = Color(0xFF151619)
    val termHeader = Color(0xFF1E2025)
    val termBorder = if (isRunning) palette.accentTerracotta.copy(alpha = 0.7f) else Color(0xFF32353D)
    val greenAccent = Color(0xFF34D399)
    val amberAccent = Color(0xFFFBBF24)
    val redAccent = Color(0xFFF87171)

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX = (offsetX + dragAmount.x).coerceIn(-420f, 420f)
                    offsetY = (offsetY + dragAmount.y).coerceIn(-680f, 380f)
                }
            },
    ) {
        AnimatedContent(
            targetState = isMinimized,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
            label = "floating_terminal_mode",
        ) { minimized ->
            if (minimized) {
                // Compact Draggable Floating Pill
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = termBg,
                    border = BorderStroke(1.dp, termBorder),
                    shadowElevation = 6.dp,
                    modifier = Modifier.clickable { onToggleMinimize() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .alpha(if (isRunning) dotAlpha else 1f)
                                .clip(CircleShape)
                                .background(if (isRunning) palette.accentTerracotta else greenAccent)
                        )
                        Spacer(Modifier.width(7.dp))
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = "Live Terminal",
                            tint = Color(0xFFE5E7EB),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                editedFiles.isNotEmpty() -> "Live • ${editedFiles.size} edits"
                                isRunning -> "Live Terminal"
                                else -> "Logs (${logs.size})"
                            },
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFF3F4F6),
                        )
                    }
                }
            } else {
                // Expanded Compact Draggable Mini Terminal Window
                val logListState = rememberLazyListState()
                LaunchedEffect(logs.size) {
                    if (logs.isNotEmpty()) {
                        logListState.animateScrollToItem(logs.lastIndex)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = termBg,
                    border = BorderStroke(1.dp, termBorder),
                    shadowElevation = 10.dp,
                    modifier = Modifier.width(316.dp),
                ) {
                    Column {
                        // Header bar (drag handle)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(termHeader)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .alpha(if (isRunning) dotAlpha else 1f)
                                        .clip(CircleShape)
                                        .background(if (isRunning) palette.accentTerracotta else greenAccent)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = if (isRunning) "LIVE TERMINAL" else "TERMINAL LOG",
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE5E7EB),
                                    maxLines = 1,
                                )
                                if (editedFiles.isNotEmpty()) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = greenAccent.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = "${editedFiles.size} edited",
                                            fontSize = 9.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                            color = greenAccent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = "Clear",
                                    tint = Color(0xFF9CA3AF),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .clickable { onClearLogs() }
                                        .padding(2.dp),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Minimize,
                                    contentDescription = "Minimize",
                                    tint = Color(0xFF9CA3AF),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .clickable { onToggleMinimize() }
                                        .padding(2.dp),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = Color(0xFF9CA3AF),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .clickable { onClose() }
                                        .padding(2.dp),
                                )
                            }
                        }

                        // Live monospace terminal stream
                        LazyColumn(
                            state = logListState,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(166.dp),
                        ) {
                            if (logs.isEmpty()) {
                                item {
                                    Text(
                                        text = "Waiting for background file edits...",
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFF6B7280),
                                    )
                                }
                            } else {
                                items(logs) { line ->
                                    val lineColor = when {
                                        line.startsWith("[EDIT]") || line.startsWith("[NEW]") -> greenAccent
                                        line.startsWith("$ ") || line.startsWith("> ") -> palette.accentTerracotta
                                        line.startsWith("[WATCH]") -> amberAccent
                                        line.contains("error", ignoreCase = true) || line.contains("fail", ignoreCase = true) -> redAccent
                                        else -> Color(0xFFD1D5DB)
                                    }
                                    Text(
                                        text = line,
                                        fontSize = 10.8.sp,
                                        lineHeight = 14.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = lineColor,
                                        maxLines = 3,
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
