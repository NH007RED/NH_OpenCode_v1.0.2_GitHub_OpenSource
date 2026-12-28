package com.nh.opencode.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class TouchWave(
    val origin: Offset,
    val startNanos: Long,
)

/**
 * Global non-blocking monochrome OpenCode kinetic dash-field & finger touch ripple overlay.
 * Observes touches in PointerEventPass.Initial without consuming events so scrolling,
 * typing, and button taps work identically across every page of NH OpenCode.
 */
@Composable
fun OpenCodeTouchFieldOverlay(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var isTouching by remember { mutableStateOf(false) }
    var fingerPos by remember { mutableStateOf(Offset.Unspecified) }
    var energy by remember { mutableFloatStateOf(0f) }
    var phase by remember { mutableFloatStateOf(0f) }
    var frameClockNanos by remember { mutableStateOf(0L) }
    val waves = remember { mutableStateListOf<TouchWave>() }

    // Frame loop runs ONLY while touching or fading out (zero idle overhead)
    LaunchedEffect(isTouching, waves.size) {
        if (!isTouching && waves.isEmpty() && energy <= 0.005f) return@LaunchedEffect
        var lastNanos = 0L
        while (isTouching || energy > 0.005f || waves.isNotEmpty()) {
            withFrameNanos { now ->
                frameClockNanos = now
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                phase += dt * 5.8f
                energy = if (isTouching) {
                    (energy + dt * 7.5f).coerceAtMost(1f)
                } else {
                    (energy - dt * 1.9f).coerceAtLeast(0f)
                }
                // Prune finished ripple waves (> 650ms)
                var idx = waves.size - 1
                while (idx >= 0) {
                    val ageSec = (now - waves[idx].startNanos) / 1_000_000_000f
                    if (ageSec > 0.65f) {
                        waves.removeAt(idx)
                    }
                    idx--
                }
            }
        }
        energy = 0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val active = event.changes.firstOrNull { it.pressed }
                        if (active != null) {
                            val wasDown = isTouching
                            fingerPos = active.position
                            isTouching = true
                            if (!wasDown) {
                                val nowNs = System.nanoTime()
                                if (waves.size >= 5) waves.removeAt(0)
                                waves.add(TouchWave(origin = active.position, startNanos = nowNs))
                            }
                        } else {
                            isTouching = false
                        }
                    }
                }
            }
    ) {
        content()

        if (energy > 0.005f || waves.isNotEmpty()) {
            val ink = if (isDark) Color(0xFFFFFFFF) else Color(0xFF111111)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val nowNs = if (frameClockNanos != 0L) frameClockNanos else System.nanoTime()
                val stepPx = 14.dp.toPx()
                val radiusPx = 155.dp.toPx()
                val dashHalfPx = 3.2.dp.toPx()
                val dashStrokePx = 1.35.dp.toPx()

                // 1. Reactive OpenCode Monochrome Halftone Dash Field around finger
                if (energy > 0.005f && fingerPos != Offset.Unspecified) {
                    val cx = fingerPos.x
                    val cy = fingerPos.y
                    val startX = (((cx - radiusPx) / stepPx).toInt() * stepPx).coerceAtLeast(0f)
                    val endX = (cx + radiusPx).coerceAtMost(size.width)
                    val startY = (((cy - radiusPx) / stepPx).toInt() * stepPx).coerceAtLeast(0f)
                    val endY = (cy + radiusPx).coerceAtMost(size.height)

                    var y = startY
                    while (y <= endY) {
                        var x = startX
                        while (x <= endX) {
                            val dx = x - cx
                            val dy = y - cy
                            val dist = hypot(dx, dy)
                            if (dist < radiusPx && dist > 6f) {
                                val norm = 1f - (dist / radiusPx)
                                val falloff = norm * norm
                                val wave = sin(dist * 0.048f - phase)
                                val angle = atan2(dy, dx) + 1.5708f + wave * 0.85f
                                val len = dashHalfPx * (0.65f + 0.55f * norm)
                                val ox = cos(angle) * len
                                val oy = sin(angle) * len
                                val alpha = (falloff * energy * (0.28f + 0.14f * ((wave + 1f) * 0.5f))).coerceIn(0f, 0.45f)
                                drawLine(
                                    color = ink.copy(alpha = alpha),
                                    start = Offset(x - ox, y - oy),
                                    end = Offset(x + ox, y + oy),
                                    strokeWidth = dashStrokePx,
                                    cap = StrokeCap.Round,
                                )
                            }
                            x += stepPx
                        }
                        y += stepPx
                    }

                    // Soft monochrome touch indicator dot under finger (matches OpenCode video)
                    drawCircle(
                        color = ink.copy(alpha = 0.14f * energy),
                        radius = 16.dp.toPx(),
                        center = fingerPos,
                    )
                    drawCircle(
                        color = ink.copy(alpha = 0.28f * energy),
                        radius = 16.dp.toPx(),
                        center = fingerPos,
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                }

                // 2. Smooth expanding monochrome tap ripple ring
                for (w in waves) {
                    val prog = (((nowNs - w.startNanos) / 1_000_000_000f) / 0.65f).coerceIn(0f, 1f)
                    val eased = 1f - (1f - prog) * (1f - prog) * (1f - prog)
                    val ringR = 14.dp.toPx() + eased * 96.dp.toPx()
                    val ringAlpha = (1f - prog) * 0.26f
                    if (ringAlpha > 0.005f) {
                        drawCircle(
                            color = ink.copy(alpha = ringAlpha),
                            radius = ringR,
                            center = w.origin,
                            style = Stroke(width = 1.8.dp.toPx()),
                        )
                    }
                }
            }
        }
    }
}
